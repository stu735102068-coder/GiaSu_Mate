package com.example.giasumate;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.giasumate.activity.LoginActivity;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.fragment.DashboardFragment;
import com.example.giasumate.fragment.PlaceholderFragment;
import com.example.giasumate.model.Tutor;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firebaseAuth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        // Chặn người chưa đăng nhập
        if (currentUser == null) {
            goToLogin();
            return;
        }

        DatabaseHelper db = new DatabaseHelper(this);

        Tutor tutor = db.getTutorByUid(currentUser.getUid());

        if (tutor == null) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                selectedFragment = new DashboardFragment();
            } else if (itemId == R.id.nav_students) {
                selectedFragment = PlaceholderFragment.newInstance(
                        "Quản lý Học sinh",
                        "Tính năng đang được phát triển theo kế hoạch GSM-05.",
                        R.drawable.ic_nav_student
                );
            } else if (itemId == R.id.nav_schedule) {
                selectedFragment = PlaceholderFragment.newInstance(
                        "Quản lý Lịch dạy",
                        "Tính năng đang được phát triển theo kế hoạch GSM-06.",
                        R.drawable.ic_nav_calendar
                );
            } else if (itemId == R.id.nav_homework) {
                selectedFragment = PlaceholderFragment.newInstance(
                        "Quản lý Bài tập",
                        "Tính năng đang được phát triển theo kế hoạch GSM-07.",
                        R.drawable.ic_nav_homework
                );
            } else if (itemId == R.id.nav_tuition) {
                selectedFragment = PlaceholderFragment.newInstance(
                        "Quản lý Học phí",
                        "Tính năng đang được phát triển theo kế hoạch GSM-08.",
                        R.drawable.ic_nav_tuition
                );
            }

            if (selectedFragment != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                return true;
            }

            return false;
        });

        // Đặt trang chủ mặc định ban đầu
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    public void logout() {
        firebaseAuth.signOut();

        getSharedPreferences("GiaSuMateSession", MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}