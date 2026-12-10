
package com.example.giasumate.activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;


import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.MainActivity;
import com.example.giasumate.R;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.model.Tutor;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;

public class LoginActivity extends AppCompatActivity {

    private EditText edtEmail, edtPassword;
    private Button btnLogin;
    private ProgressBar progressLogin;

    private FirebaseAuth firebaseAuth;
    private DatabaseHelper databaseHelper;
    private SyncManager syncManager;

    // Chặn gọi đăng nhập hoặc khôi phục lặp lại
    private boolean processing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        firebaseAuth = FirebaseAuth.getInstance();
        databaseHelper = new DatabaseHelper(this);
        syncManager = new SyncManager(databaseHelper);

        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressLogin = findViewById(R.id.progressLogin);

        TextView tvForgotPassword =
                findViewById(R.id.tvForgotPassword);

        TextView tvGoToRegister =
                findViewById(R.id.tvGoToRegister);

        btnLogin.setOnClickListener(v -> login());

        tvForgotPassword.setOnClickListener(
                v -> showResetPasswordDialog()
        );

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    RegisterActivity.class
            );
            startActivity(intent);
        });
    }

    @Override
    protected void onStart() {
        super.onStart();

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        // Tự động đăng nhập nếu Firebase còn phiên
        if (user != null && !processing) {
            processing = true;
            setLoading(true);
            restoreSession(user.getUid());
        }
    }

    private void showMessage(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);

        progressLogin.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    private void login() {

        if (processing) return;

        String email = edtEmail.getText()
                .toString().trim();

        String password = edtPassword.getText()
                .toString();

        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            edtEmail.setError("Email không hợp lệ");
            edtEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            edtPassword.setError("Vui lòng nhập mật khẩu");
            edtPassword.requestFocus();
            return;
        }

        processing = true;
        setLoading(true);

        firebaseAuth
                .signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {
                        processing = false;
                        setLoading(false);

                        Log.e("LoginActivity", "Firebase Auth authentication failed", task.getException());

                        showMessage(
                                "Đăng nhập thất bại. Vui lòng kiểm tra email, mật khẩu hoặc kết nối mạng."
                        );
                        return;
                    }

                    FirebaseUser user =
                            firebaseAuth.getCurrentUser();

                    if (user == null) {
                        processing = false;
                        setLoading(false);
                        showMessage(
                                "Không lấy được thông tin tài khoản Firebase."
                        );
                        return;
                    }

                    // Tiếp tục sang bước khôi phục phiên
                    restoreSession(user.getUid());
                });
    }

    private void restoreSession(String uid) {

        // 1. Kiểm tra máy đã có Tutor cùng UID
        Tutor tutor = databaseHelper.getTutorByUid(uid);

        if (tutor != null) {
            finishLogin(tutor.getTutor_id(), uid);
            return;
        }

        // Kiểm tra xung đột UID / Email trong SQLite nếu email trùng nhưng UID khác
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        String currentEmail = (currentUser != null) ? currentUser.getEmail() : null;
        if (currentEmail != null) {
            Tutor existingByEmail = databaseHelper.getTutorByEmail(currentEmail);
            if (existingByEmail != null && existingByEmail.getFirebase_uid() != null
                    && !existingByEmail.getFirebase_uid().equals(uid)) {
                processing = false;
                setLoading(false);
                Log.w("LoginActivity", "Account conflict: SQLite record has a different UID for this email.");
                showMessage(
                        "Đăng nhập Firebase thành công nhưng phát hiện xung đột dữ liệu trên thiết bị. " +
                                "Không thể khôi phục hồ sơ."
                );
                return;
            }
        }

        // 2. Kéo dữ liệu từ Firebase Realtime Database về SQLite
        syncManager.pullAllFromFirebase(
                uid,
                (success, message) -> {

                    if (!success) {
                        processing = false;
                        setLoading(false);
                        Log.e("LoginActivity", "Pull profile from Firebase failed: " + message);
                        showMessage(
                                "Đăng nhập Firebase thành công nhưng lỗi khôi phục dữ liệu: " + message
                        );
                        return;
                    }

                    Tutor restored =
                            databaseHelper.getTutorByUid(uid);

                    if (restored == null) {
                        processing = false;
                        setLoading(false);
                        Log.w("LoginActivity", "No profile found in RTDB or SQLite for UID: " + uid);
                        showMessage(
                                "Đăng nhập Firebase thành công nhưng chưa tìm thấy hồ sơ gia sư trên hệ thống."
                        );
                        return;
                    }

                    finishLogin(
                            restored.getTutor_id(),
                            uid
                    );
                }
        );
    }

    private void finishLogin(long tutorId, String uid) {

        getSharedPreferences(
                "GiaSuMateSession",
                MODE_PRIVATE
        )
                .edit()
                .putLong("tutor_id", tutorId)
                .putString("firebase_uid", uid)
                .apply();

        processing = false;
        setLoading(false);

        Intent intent = new Intent(
                LoginActivity.this,
                MainActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void showResetPasswordDialog() {

        EditText input = new EditText(this);

        input.setSingleLine(true);
        input.setHint("Nhập email đã đăng ký");

        input.setInputType(
                InputType.TYPE_CLASS_TEXT |
                        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        input.setText(
                edtEmail.getText().toString().trim()
        );

        // Bọc EditText để hộp thoại có khoảng cách
        android.widget.LinearLayout wrapper =
                new android.widget.LinearLayout(this);

        wrapper.setPadding(48, 8, 48, 0);
        wrapper.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Quên mật khẩu")
                .setMessage(
                        "Nhập email để nhận liên kết " +
                                "đặt lại mật khẩu."
                )
                .setView(wrapper)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Gửi yêu cầu", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                ).setOnClickListener(v -> {

                    String email = input.getText()
                            .toString().trim();

                    if (email.isEmpty() ||
                            !Patterns.EMAIL_ADDRESS
                                    .matcher(email).matches()) {

                        input.setError("Email không hợp lệ");
                        return;
                    }

                    dialog.getButton(
                            AlertDialog.BUTTON_POSITIVE
                    ).setEnabled(false);

                    firebaseAuth
                            .sendPasswordResetEmail(email)
                            .addOnCompleteListener(task -> {

                                dialog.getButton(
                                        AlertDialog.BUTTON_POSITIVE
                                ).setEnabled(true);

                                if (task.isSuccessful()) {
                                    dialog.dismiss();
                                    showMessage(
                                            "Nếu email hợp lệ, liên kết đặt lại mật khẩu đã được gửi. Hãy kiểm tra hộp thư và Spam."
                                    );
                                } else {
                                    Exception e = task.getException();
                                    Log.e("LoginActivity", "Password reset request failed", e);
                                    dialog.dismiss();

                                    boolean isNetworkOrRateLimit = false;
                                    if (e instanceof FirebaseNetworkException || e instanceof FirebaseTooManyRequestsException) {
                                        isNetworkOrRateLimit = true;
                                    } else if (e instanceof FirebaseAuthException) {
                                        String code = ((FirebaseAuthException) e).getErrorCode();
                                        if ("ERROR_TOO_MANY_REQUESTS".equals(code) || "ERROR_NETWORK_REQUEST_FAILED".equals(code)) {
                                            isNetworkOrRateLimit = true;
                                        }
                                    } else if (e != null && e.getMessage() != null) {
                                        String msg = e.getMessage().toLowerCase();
                                        if (msg.contains("network") || msg.contains("quota") || msg.contains("too many") || msg.contains("blocked")) {
                                            isNetworkOrRateLimit = true;
                                        }
                                    }

                                    if (isNetworkOrRateLimit) {
                                        showMessage(
                                                "Yêu cầu chưa được xử lý. Vui lòng kiểm tra kết nối mạng và thử lại sau."
                                        );
                                    } else {
                                        showMessage(
                                                "Nếu email hợp lệ, liên kết đặt lại mật khẩu đã được gửi. Hãy kiểm tra hộp thư và Spam."
                                        );
                                    }
                                }
                            });
                })
        );

        dialog.show();
    }
}
