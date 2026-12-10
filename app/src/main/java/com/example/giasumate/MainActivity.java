
package com.example.giasumate;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.activity.LoginActivity;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Tutor;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        FirebaseUser currentUser =
                firebaseAuth.getCurrentUser();

        // Chặn người chưa đăng nhập
        if (currentUser == null) {
            goToLogin();
            return;
        }

        DatabaseHelper db = new DatabaseHelper(this);

        Tutor tutor = db.getTutorByUid(
                currentUser.getUid()
        );

        if (tutor == null) {
            goToLogin();
            return;
        }

        // Đây chỉ là màn hình kiểm thử GSM-03
        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        layout.setPadding(32, 80, 32, 32);
        layout.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText("GiaSư Mate");
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);

        TextView message = new TextView(this);
        message.setText(
                "Đăng nhập thành công!\nXin chào, "
                        + tutor.getFullName()
        );
        message.setTextSize(18);
        message.setGravity(Gravity.CENTER);

        Button logoutButton = new Button(this);
        logoutButton.setText("Đăng xuất");

        layout.addView(title);
        layout.addView(message);
        layout.addView(logoutButton);

        setContentView(layout);

        logoutButton.setOnClickListener(
                v -> logout()
        );
    }

    private void logout() {
        firebaseAuth.signOut();

        getSharedPreferences(
                "GiaSuMateSession",
                MODE_PRIVATE
        )
                .edit()
                .clear()
                .apply();

        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(
                this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
