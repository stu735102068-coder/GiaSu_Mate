package com.example.giasumate.activity;

import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.fragment.TuitionFragment;

public class TuitionActivity extends AppCompatActivity {

    public static final String EXTRA_TUTOR_ID = "extra_tutor_id";
    public static final String EXTRA_STUDENT_ID = "extra_student_id";
    public static final String EXTRA_MONTH_YEAR = "extra_month_year";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FrameLayout container = new FrameLayout(this);
        container.setId(android.R.id.content);
        setContentView(container);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(android.R.id.content, new TuitionFragment())
                    .commit();
        }
    }
}
