package com.example.giasumate.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.adapter.StudentAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentListActivity extends AppCompatActivity {

    public static final String EXTRA_STUDENT_ID = "student_id";

    private RecyclerView rvStudents;
    private LinearLayout layoutEmptyState;
    private TextView tvStudentSummary;
    private TextView tvEmptyTitle;
    private TextView tvEmptySubtitle;
    private SearchView searchViewStudent;
    private ChipGroup chipGroupStatus;
    private FloatingActionButton fabAddStudent;

    private DatabaseHelper databaseHelper;
    private StudentAdapter adapter;

    private final List<Student> allStudents = new ArrayList<>();
    private String currentQuery = "";
    private String currentStatusFilter = "Tất cả";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_list);

        databaseHelper = new DatabaseHelper(this);

        rvStudents = findViewById(R.id.rvStudents);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        tvStudentSummary = findViewById(R.id.tvStudentSummary);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptySubtitle = findViewById(R.id.tvEmptySubtitle);
        searchViewStudent = findViewById(R.id.searchViewStudent);
        chipGroupStatus = findViewById(R.id.chipGroupStatus);
        fabAddStudent = findViewById(R.id.fabAddStudent);

        rvStudents.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StudentAdapter(this, student -> {
            Intent intent = new Intent(StudentListActivity.this, StudentDetailActivity.class);
            intent.putExtra(EXTRA_STUDENT_ID, student.getStudent_id());
            startActivity(intent);
        });
        rvStudents.setAdapter(adapter);

        setupSearchView();
        setupStatusFilter();
        setupAddButton();

        loadStudentsFromLocalDb();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStudentsFromLocalDb();
    }

    private void setupSearchView() {
        searchViewStudent.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                currentQuery = query != null ? query.trim() : "";
                applyFilters();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentQuery = newText != null ? newText.trim() : "";
                applyFilters();
                return true;
            }
        });
    }

    private void setupStatusFilter() {
        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds == null || checkedIds.isEmpty()) {
                currentStatusFilter = "Tất cả";
            } else {
                int checkedId = checkedIds.get(0);
                if (checkedId == R.id.chipActive) {
                    currentStatusFilter = "Đang học";
                } else if (checkedId == R.id.chipPaused) {
                    currentStatusFilter = "Tạm nghỉ";
                } else {
                    currentStatusFilter = "Tất cả";
                }
            }
            applyFilters();
        });
    }

    private void setupAddButton() {
        fabAddStudent.setOnClickListener(v -> {
            try {
                Intent intent = new Intent(StudentListActivity.this, AddEditStudentActivity.class);
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "Chức năng thêm học sinh sẽ có ở GSM-06.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadStudentsFromLocalDb() {
        allStudents.clear();
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            Tutor tutor = databaseHelper.getTutorByUid(currentUser.getUid());
            if (tutor != null) {
                List<Student> loaded = databaseHelper.getStudentsByTutor(tutor.getTutor_id());
                if (loaded != null) {
                    allStudents.addAll(loaded);
                }
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        List<Student> filtered = new ArrayList<>();
        String normalizedQuery = normalizeText(currentQuery);

        for (Student s : allStudents) {
            if (s == null) continue;

            String status = s.getStatus() != null ? s.getStatus().trim() : "Đang học";
            boolean matchesStatus = "Tất cả".equals(currentStatusFilter)
                    || currentStatusFilter.equalsIgnoreCase(status);

            if (!matchesStatus) {
                continue;
            }

            if (normalizedQuery.isEmpty()) {
                filtered.add(s);
            } else {
                String name = normalizeText(s.getFullName());
                String gradeSubject = normalizeText(s.getGradeSubject());
                if (name.contains(normalizedQuery) || gradeSubject.contains(normalizedQuery)) {
                    filtered.add(s);
                }
            }
        }

        adapter.setStudents(filtered);
        updateSummaryAndEmptyState(filtered.size());
    }

    private void updateSummaryAndEmptyState(int filteredCount) {
        tvStudentSummary.setText(filteredCount + " / " + allStudents.size() + " học sinh");

        if (filteredCount == 0) {
            rvStudents.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);

            if (allStudents.isEmpty()) {
                tvEmptyTitle.setText("Chưa có học sinh nào");
                tvEmptySubtitle.setText("Nhấn nút + để thêm hồ sơ học sinh đầu tiên của bạn.");
            } else {
                tvEmptyTitle.setText("Không tìm thấy học sinh phù hợp");
                tvEmptySubtitle.setText("Thử thay đổi từ khóa tìm kiếm hoặc chọn bộ lọc trạng thái khác.");
            }
        } else {
            rvStudents.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
        }
    }

    private String normalizeText(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase(Locale.getDefault()).trim();
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}