package com.example.giasumate.activity;

import android.content.Intent;
import android.os.Bundle;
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
import com.example.giasumate.model.Tutor;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText edtFullName;
    private EditText edtEmail;
    private EditText edtPhone;
    private EditText edtSubject;
    private EditText edtPassword;
    private EditText edtConfirmPassword;

    private Button btnRegister;
    private ProgressBar progressRegister;

    private FirebaseAuth firebaseAuth;
    private DatabaseHelper databaseHelper;

    // Kiểm tra URL này khớp Firebase Console.
    private static final String DB_URL =
            "https://giasu-mate-default-rtdb.asia-southeast1.firebasedatabase.app";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_register);

        firebaseAuth = FirebaseAuth.getInstance();
        databaseHelper = new DatabaseHelper(this);

        edtFullName = findViewById(R.id.edtFullName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPhone = findViewById(R.id.edtPhone);
        edtSubject = findViewById(R.id.edtSubject);
        edtPassword = findViewById(R.id.edtPassword);
        edtConfirmPassword =
                findViewById(R.id.edtConfirmPassword);

        btnRegister = findViewById(R.id.btnRegister);
        progressRegister =
                findViewById(R.id.progressRegister);

        TextView tvGoToLogin =
                findViewById(R.id.tvGoToLogin);

        btnRegister.setOnClickListener(
                v -> registerTutor()
        );

        tvGoToLogin.setOnClickListener(
                v -> finish()
        );
    }

    private void showMessage(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void setLoading(boolean loading) {
        btnRegister.setEnabled(!loading);
        progressRegister.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    private void registerTutor() {

        String name = edtFullName.getText()
                .toString().trim();

        String email = edtEmail.getText()
                .toString().trim();

        String phone = edtPhone.getText()
                .toString().trim();

        String subject = edtSubject.getText()
                .toString().trim();

        String password = edtPassword.getText()
                .toString();

        String confirm = edtConfirmPassword.getText()
                .toString();

        // 1. Kiểm tra họ tên
        if (name.isEmpty()) {
            edtFullName.setError("Vui lòng nhập họ tên");
            edtFullName.requestFocus();
            return;
        }

        // 2. Kiểm tra email
        if (email.isEmpty() ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            edtEmail.setError("Email không hợp lệ");
            edtEmail.requestFocus();
            return;
        }

        // 3. Kiểm tra mật khẩu
        if (password.length() < 6) {
            edtPassword.setError(
                    "Mật khẩu phải có ít nhất 6 ký tự"
            );
            edtPassword.requestFocus();
            return;
        }

        // 4. Kiểm tra xác nhận mật khẩu
        if (!password.equals(confirm)) {
            edtConfirmPassword.setError(
                    "Mật khẩu xác nhận không khớp"
            );
            edtConfirmPassword.requestFocus();
            return;
        }

        setLoading(true);

        // 5. Tạo tài khoản Firebase Authentication
        firebaseAuth
                .createUserWithEmailAndPassword(
                        email, password
                )
                .addOnCompleteListener(this, task -> {

                    if (!task.isSuccessful()) {
                        setLoading(false);

                        Exception error = task.getException();

                        if (error instanceof
                                FirebaseAuthUserCollisionException) {

                            edtEmail.setError(
                                    "Email đã được sử dụng"
                            );

                        } else {
                            showMessage(
                                    "Không đăng ký được. " +
                                            "Kiểm tra kết nối và thử lại."
                            );
                        }
                        return;
                    }

                    FirebaseUser user =
                            firebaseAuth.getCurrentUser();

                    if (user == null) {
                        setLoading(false);
                        showMessage(
                                "Không lấy được tài khoản Firebase"
                        );
                        return;
                    }

                    // 6. Lưu hồ sơ gia sư
                    saveTutorProfile(
                            user.getUid(),
                            name,
                            email,
                            phone,
                            subject
                    );
                });
    }

    private void saveTutorProfile(
            String uid,
            String name,
            String email,
            String phone,
            String subject) {

        Map<String, Object> profile = new HashMap<>();

        profile.put("fullName", name);
        profile.put("email", email);
        profile.put("phone", phone);
        profile.put("subject", subject);

        DatabaseReference ref =
                FirebaseDatabase.getInstance(DB_URL)
                        .getReference("GiaSuMate")
                        .child(uid)
                        .child("profile");

        // Lưu Cloud trước, chờ callback kết quả
        ref.setValue(profile)
                .addOnCompleteListener(task -> {

                    if (!task.isSuccessful()) {
                        setLoading(false);

                        // Không xóa tài khoản Auth vừa tạo.
                        // Gia sư có thể đăng nhập lại
                        // để hoàn thiện hồ sơ.
                        firebaseAuth.signOut();

                        showMessage(
                                "Tài khoản đã tạo nhưng chưa " +
                                        "lưu được hồ sơ Firebase. " +
                                        "Hãy kiểm tra kết nối."
                        );
                        return;
                    }

                    Tutor tutor = new Tutor(
                            0,
                            uid,
                            name,
                            email,
                            phone,
                            subject
                    );

                    long tutorId;

                    try {
                        // Hàm thực tế của GSM-02
                        tutorId = databaseHelper
                                .insertOrUpdateTutor(tutor);
                    } catch (Exception e) {
                        tutorId = -1;
                    }

                    if (tutorId <= 0) {
                        setLoading(false);
                        firebaseAuth.signOut();

                        showMessage(
                                "Đã lưu hồ sơ Firebase nhưng " +
                                        "chưa lưu được SQLite. " +
                                        "Hãy thử đăng nhập lại."
                        );
                        return;
                    }

                    // 7. Lưu phiên gia sư
                    getSharedPreferences(
                            "GiaSuMateSession",
                            MODE_PRIVATE
                    )
                            .edit()
                            .putLong("tutor_id", tutorId)
                            .putString("firebase_uid", uid)
                            .apply();

                    setLoading(false);

                    showMessage(
                            "Đăng ký thành công!"
                    );

                    // 8. Chuyển vào trang chủ
                    Intent intent = new Intent(
                            RegisterActivity.this,
                            MainActivity.class
                    );

                    intent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                    );

                    startActivity(intent);
                    finish();
                });
    }
}
