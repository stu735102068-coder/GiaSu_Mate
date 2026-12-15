package com.example.giasumate.activity;

import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.fragment.StudentListFragment;

public class StudentListActivity extends AppCompatActivity {

    public static final String EXTRA_STUDENT_ID = "student_id";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout container = new FrameLayout(this);
        container.setId(android.R.id.content);
        setContentView(container);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(android.R.id.content, new StudentListFragment())
                    .commit();
        }
    }
}
