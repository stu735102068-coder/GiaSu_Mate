package com.example.giasumate.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.activity.HomeworkDetailActivity;
import com.example.giasumate.activity.HomeworkFormActivity;
import com.example.giasumate.adapter.HomeworkAdapter;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.ImageStorage;
import com.example.giasumate.util.SessionHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeworkFragment extends Fragment implements HomeworkAdapter.OnHomeworkActionListener {

    private DatabaseHelper databaseHelper;
    private HomeworkAdapter adapter;

    private ChipGroup chipGroupStatus;
    private Chip chipAll, chipPending, chipSubmitted, chipGraded;
    private TextView tvEmpty;
    private TextView tvPendingCount;

    private final List<Homework> allHomeworks = new ArrayList<>();
    private final Map<Integer, Student> studentMap = new HashMap<>();
    private String selectedStatus = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_homework, container, false);
        databaseHelper = new DatabaseHelper(requireContext());

        chipGroupStatus = view.findViewById(R.id.chipGroupStatus);
        chipAll = view.findViewById(R.id.chipAll);
        chipPending = view.findViewById(R.id.chipPending);
        chipSubmitted = view.findViewById(R.id.chipSubmitted);
        chipGraded = view.findViewById(R.id.chipGraded);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvPendingCount = view.findViewById(R.id.tvPendingCount);

        RecyclerView rvHomework = view.findViewById(R.id.rvHomework);
        rvHomework.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HomeworkAdapter(this);
        rvHomework.setAdapter(adapter);

        chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            int id = checkedIds.isEmpty() ? R.id.chipAll : checkedIds.get(0);
            if (id == R.id.chipPending) {
                selectedStatus = HomeworkRules.STATUS_PENDING;
            } else if (id == R.id.chipSubmitted) {
                selectedStatus = HomeworkRules.STATUS_SUBMITTED;
            } else if (id == R.id.chipGraded) {
                selectedStatus = HomeworkRules.STATUS_GRADED;
            } else {
                selectedStatus = null;
            }
            applyFilter();
        });

        view.findViewById(R.id.layoutPendingBanner).setOnClickListener(v -> chipSubmitted.setChecked(true));

        view.findViewById(R.id.tvSegmentTuition).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_navigation);
            if (nav != null) nav.setSelectedItemId(R.id.nav_tuition);
        });

        view.findViewById(R.id.btnSendReport).setOnClickListener(v ->
                Toast.makeText(requireContext(), "Tính năng gửi báo cáo Email đang được phát triển.", Toast.LENGTH_SHORT).show());

        view.findViewById(R.id.fabAddHomework).setOnClickListener(v -> {
            if (studentMap.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Chưa có học sinh nào. Hãy thêm học sinh trước khi giao bài tập.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(requireContext(), HomeworkFormActivity.class));
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        Tutor tutor = SessionHelper.getCurrentTutor(requireContext(), databaseHelper);
        allHomeworks.clear();
        studentMap.clear();
        if (tutor != null) {
            for (Student s : databaseHelper.getStudentsByTutor(tutor.getTutor_id())) {
                studentMap.put(s.getStudent_id(), s);
            }
            allHomeworks.addAll(databaseHelper.getHomeworksByTutor(tutor.getTutor_id()));
        }
        updateCounters();
        applyFilter();
    }

    private void updateCounters() {
        int pending = 0, submitted = 0, graded = 0;
        for (Homework hw : allHomeworks) {
            if (HomeworkRules.STATUS_PENDING.equals(hw.getStatus())) pending++;
            else if (HomeworkRules.STATUS_SUBMITTED.equals(hw.getStatus())) submitted++;
            else if (HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) graded++;
        }
        chipAll.setText("Tất cả (" + allHomeworks.size() + ")");
        chipPending.setText("Chưa nộp (" + pending + ")");
        chipSubmitted.setText("Chờ chấm (" + submitted + ")");
        chipGraded.setText("Đã chấm (" + graded + ")");
        tvPendingCount.setText(submitted + " bài đang chờ chấm");
    }

    private void applyFilter() {
        List<Homework> filtered = new ArrayList<>();
        for (Homework hw : allHomeworks) {
            if (selectedStatus == null || selectedStatus.equals(hw.getStatus())) {
                filtered.add(hw);
            }
        }
        filtered.sort(HomeworkRules::compareForList);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar calendar = Calendar.getInstance();
        String today = sdf.format(calendar.getTime());
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        String yesterday = sdf.format(calendar.getTime());
        adapter.submit(filtered, studentMap, today, yesterday);

        boolean empty = filtered.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            tvEmpty.setText(selectedStatus == null
                    ? "Chưa có bài tập nào.\nNhấn + để giao bài tập mới."
                    : "Không có bài tập ở trạng thái \"" + selectedStatus + "\".");
        }
    }

    @Override
    public void onHomeworkClick(Homework homework) {
        Intent intent = new Intent(requireContext(), HomeworkDetailActivity.class);
        intent.putExtra(HomeworkDetailActivity.EXTRA_ASSIGNMENT_KEY, HomeworkRules.assignmentKeyOf(homework));
        intent.putExtra(HomeworkDetailActivity.EXTRA_FOCUS_HOMEWORK_ID, homework.getHomework_id());
        startActivity(intent);
    }

    @Override
    public void onHomeworkLongClick(Homework homework) {
        String[] options = {"Sửa bài tập", "Xóa bài tập của học sinh này"};
        new AlertDialog.Builder(requireContext())
                .setTitle(homework.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(requireContext(), HomeworkFormActivity.class);
                        intent.putExtra(HomeworkFormActivity.EXTRA_ASSIGNMENT_KEY, HomeworkRules.assignmentKeyOf(homework));
                        startActivity(intent);
                    } else {
                        confirmDelete(homework);
                    }
                })
                .show();
    }

    private void confirmDelete(Homework homework) {
        Student student = studentMap.get(homework.getStudentId());
        String who = student != null ? " của " + student.getFullName() : "";
        new AlertDialog.Builder(requireContext())
                .setTitle("Xóa bài tập")
                .setMessage("Bạn có chắc muốn xóa bài \"" + homework.getTitle() + "\"" + who
                        + "? Ảnh bài làm, điểm và nhận xét sẽ bị xóa vĩnh viễn.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (dialog, which) -> {
                    if (databaseHelper.deleteHomework(homework.getHomework_id()) > 0) {
                        ImageStorage.deleteIfOwned(requireContext(), homework.getImageUri());
                        new SyncManager(databaseHelper).deleteHomeworkNode(
                                SessionHelper.getFirebaseUid(requireContext()), homework.getHomework_id());
                        Toast.makeText(requireContext(), "Đã xóa bài tập", Toast.LENGTH_SHORT).show();
                        loadData();
                    } else {
                        Toast.makeText(requireContext(), "Không xóa được bài tập", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
