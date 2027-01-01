package com.example.giasumate.fragment;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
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
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.ImageStorage;
import com.example.giasumate.util.SessionHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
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
    private final List<Student> studentList = new ArrayList<>();
    private String selectedStatus = null;

    private int selectedReportYear = 2026;
    private int selectedReportMonth = 12;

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

        // Nút Gửi báo cáo Email cho phụ huynh
        view.findViewById(R.id.btnSendReport).setOnClickListener(v -> showProgressReportDialog());

        view.findViewById(R.id.fabAddHomework).setOnClickListener(v -> {
            if (studentMap.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Chưa có học sinh nào. Hãy thêm học sinh trước khi giao bài tập.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(requireContext(), HomeworkFormActivity.class));
        });

        Calendar cal = Calendar.getInstance();
        selectedReportYear = cal.get(Calendar.YEAR);
        selectedReportMonth = cal.get(Calendar.MONTH) + 1;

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
        studentList.clear();

        if (tutor != null) {
            List<Student> loaded = databaseHelper.getStudentsByTutor(tutor.getTutor_id());
            if (loaded != null) {
                studentList.addAll(loaded);
                for (Student s : loaded) {
                    studentMap.put(s.getStudent_id(), s);
                }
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

    /**
     * Mở Hộp thoại Lập Báo cáo Tiến độ Học tập và Gửi Email cho phụ huynh
     */
    private void showProgressReportDialog() {
        if (studentList.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có học sinh nào. Vui lòng thêm học sinh ở module Học sinh trước!", Toast.LENGTH_LONG).show();
            return;
        }

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_progress_report, null, false);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        Spinner spReportStudent = dialogView.findViewById(R.id.spReportStudent);
        MaterialButton btnReportMonth = dialogView.findViewById(R.id.btnReportMonth);
        TextView tvStatSessions = dialogView.findViewById(R.id.tvStatSessions);
        TextView tvStatHomework = dialogView.findViewById(R.id.tvStatHomework);
        TextView tvStatAvgScore = dialogView.findViewById(R.id.tvStatAvgScore);
        EditText edtSummaryRemarks = dialogView.findViewById(R.id.edtSummaryRemarks);
        EditText edtImprovementSuggestions = dialogView.findViewById(R.id.edtImprovementSuggestions);
        MaterialButton btnPreviewReport = dialogView.findViewById(R.id.btnPreviewReport);
        MaterialButton btnSendEmailReport = dialogView.findViewById(R.id.btnSendEmailReport);

        List<String> studentSpinnerNames = new ArrayList<>();
        for (Student s : studentList) {
            studentSpinnerNames.add(s.getFullName() + " (" + s.getGradeSubject() + ")");
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, studentSpinnerNames);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spReportStudent.setAdapter(spinnerAdapter);

        final String[] currentMonthYear = {String.format(Locale.US, "%02d/%d", selectedReportMonth, selectedReportYear)};
        btnReportMonth.setText("Kỳ báo cáo: Tháng " + currentMonthYear[0]);

        btnReportMonth.setOnClickListener(v -> showMonthPickerForReport(btnReportMonth, currentMonthYear, () ->
                updateReportStats(spReportStudent, currentMonthYear[0], tvStatSessions, tvStatHomework, tvStatAvgScore)));

        spReportStudent.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateReportStats(spReportStudent, currentMonthYear[0], tvStatSessions, tvStatHomework, tvStatAvgScore);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Để trống các ô nhận xét và đề xuất, không tự gán phát biểu khẳng định sẵn khi chưa có dữ liệu
        edtSummaryRemarks.setText("");
        edtImprovementSuggestions.setText("");

        updateReportStats(spReportStudent, currentMonthYear[0], tvStatSessions, tvStatHomework, tvStatAvgScore);

        btnPreviewReport.setOnClickListener(v -> {
            int pos = spReportStudent.getSelectedItemPosition();
            if (pos >= 0 && pos < studentList.size()) {
                Student target = studentList.get(pos);
                String body = buildReportBodyText(target, currentMonthYear[0], edtSummaryRemarks.getText().toString(), edtImprovementSuggestions.getText().toString());
                showReportPreviewDialog(target, currentMonthYear[0], body);
            }
        });

        btnSendEmailReport.setOnClickListener(v -> {
            int pos = spReportStudent.getSelectedItemPosition();
            if (pos >= 0 && pos < studentList.size()) {
                Student target = studentList.get(pos);
                String body = buildReportBodyText(target, currentMonthYear[0], edtSummaryRemarks.getText().toString(), edtImprovementSuggestions.getText().toString());
                sendReportEmail(target, currentMonthYear[0], body);
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private boolean isHomeworkInSelectedMonth(Homework hw, String monthYear) {
        if (hw == null || monthYear == null || !monthYear.contains("/")) return false;
        String[] parts = monthYear.split("/");
        if (parts.length != 2) return false;
        String mStr = parts[0];
        String yStr = parts[1];
        String isoPrefix = yStr + "-" + mStr; // "2026-12"

        String deadline = hw.getDeadline();
        if (deadline != null && !deadline.trim().isEmpty()) {
            String d = deadline.trim();
            if (d.startsWith(isoPrefix) || d.contains(monthYear) || d.contains(mStr + "/" + yStr)) {
                return true;
            }
        }

        String submittedAt = hw.getSubmittedAt();
        if (submittedAt != null && !submittedAt.trim().isEmpty()) {
            String s = submittedAt.trim();
            if (s.startsWith(isoPrefix) || s.contains(monthYear)) {
                return true;
            }
        }
        return false;
    }

    private void updateReportStats(Spinner spStudent, String monthYear, TextView tvSessions, TextView tvHomework, TextView tvAvgScore) {
        int pos = spStudent.getSelectedItemPosition();
        if (pos < 0 || pos >= studentList.size()) return;

        Student student = studentList.get(pos);
        List<Session> taughtSessions = databaseHelper.getTaughtSessionsInMonth(student.getStudent_id(), monthYear);
        int sessionCount = taughtSessions != null ? taughtSessions.size() : 0;
        tvSessions.setText("• Buổi học đã hoàn thành: " + (sessionCount > 0 ? (sessionCount + " buổi") : "Chưa có dữ liệu"));

        int assigned = 0, submitted = 0, graded = 0;
        double scoreSum = 0;
        int scoredCount = 0;

        for (Homework hw : allHomeworks) {
            if (hw.getStudentId() == student.getStudent_id() && isHomeworkInSelectedMonth(hw, monthYear)) {
                assigned++;
                if (HomeworkRules.STATUS_SUBMITTED.equals(hw.getStatus()) || HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
                    submitted++;
                }
                if (HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
                    graded++;
                    if (!Double.isNaN(hw.getScore()) && hw.getScore() >= 0 && hw.getScore() <= 10) {
                        scoreSum += hw.getScore();
                        scoredCount++;
                    }
                }
            }
        }

        if (assigned == 0) {
            tvHomework.setText("• Bài tập: Chưa có dữ liệu trong tháng này");
        } else {
            tvHomework.setText("• Bài tập: Giao " + assigned + " · Nộp " + submitted + " · Đã chấm " + graded);
        }

        if (scoredCount > 0) {
            double avg = scoreSum / scoredCount;
            tvAvgScore.setText("• Điểm trung bình bài tập: " + HomeworkRules.formatScoreDetail(avg) + " / 10");
        } else {
            tvAvgScore.setText("• Điểm trung bình bài tập: Chưa có bài tập chấm điểm");
        }
    }

    private String buildReportBodyText(Student student, String monthYear, String remarks, String suggestions) {
        StringBuilder sb = new StringBuilder();
        sb.append("Kính gửi phụ huynh học sinh ").append(student.getFullName()).append(",\n\n");
        sb.append("Gia sư xin gửi báo cáo tiến độ học tập kỳ ").append(monthYear)
                .append(" (Lớp/Môn: ").append(student.getGradeSubject()).append("):\n\n");

        // 1. Lịch dạy & Buổi học
        sb.append("1. TỔNG QUAN BUỔI HỌC (LỊCH DẠY)\n");
        List<Session> taught = databaseHelper.getTaughtSessionsInMonth(student.getStudent_id(), monthYear);
        if (taught != null && !taught.isEmpty()) {
            sb.append("- Tổng số buổi đã dạy hoàn thành: ").append(taught.size()).append(" buổi\n");
            sb.append("- Chi tiết bài học & nhận xét:\n");
            for (int i = 0; i < taught.size(); i++) {
                Session s = taught.get(i);
                sb.append("  • Buổi ").append(i + 1).append(" (").append(s.getSessionDate()).append("): ")
                        .append(s.getLessonContent() != null && !s.getLessonContent().isEmpty() ? s.getLessonContent() : "Bài học trên lớp");
                if (s.getFeedback() != null && !s.getFeedback().trim().isEmpty()) {
                    sb.append(" [Nhận xét: ").append(s.getFeedback().trim()).append("]");
                }
                sb.append("\n");
            }
        } else {
            sb.append("- Chưa có dữ liệu buổi học hoàn thành trong tháng này.\n");
        }
        sb.append("\n");

        // 2. Bài tập
        sb.append("2. KẾT QUẢ BÀI TẬP VỀ NHÀ\n");
        int assigned = 0, submitted = 0, graded = 0;
        double scoreSum = 0;
        int scoredCount = 0;

        for (Homework hw : allHomeworks) {
            if (hw.getStudentId() == student.getStudent_id() && isHomeworkInSelectedMonth(hw, monthYear)) {
                assigned++;
                if (HomeworkRules.STATUS_SUBMITTED.equals(hw.getStatus()) || HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
                    submitted++;
                }
                if (HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
                    graded++;
                    if (!Double.isNaN(hw.getScore()) && hw.getScore() >= 0 && hw.getScore() <= 10) {
                        scoreSum += hw.getScore();
                        scoredCount++;
                    }
                }
            }
        }

        if (assigned > 0) {
            sb.append("- Bài tập đã giao: ").append(assigned).append(" bài\n");
            sb.append("- Bài tập đã nộp: ").append(submitted).append(" bài\n");
            sb.append("- Bài tập đã chấm: ").append(graded).append(" bài\n");
            if (scoredCount > 0) {
                sb.append("- Điểm trung bình bài tập: ").append(HomeworkRules.formatScoreDetail(scoreSum / scoredCount)).append(" / 10\n");
            } else {
                sb.append("- Điểm trung bình bài tập: Chưa có bài tập chấm điểm\n");
            }
        } else {
            sb.append("- Chưa có dữ liệu bài tập trong tháng này.\n");
        }
        sb.append("\n");

        // 3. Nhận xét tổng kết gia sư
        sb.append("3. NHẬN XÉT TỔNG KẾT GIA SƯ\n");
        if (remarks != null && !remarks.trim().isEmpty()) {
            sb.append(remarks.trim()).append("\n\n");
        } else {
            sb.append("(Gia sư chưa nhập nhận xét tổng kết)\n\n");
        }

        // 4. Đề xuất cải thiện
        sb.append("4. ĐỀ XUẤT CẢI THIỆN\n");
        if (suggestions != null && !suggestions.trim().isEmpty()) {
            sb.append(suggestions.trim()).append("\n\n");
        } else {
            sb.append("(Gia sư chưa nhập đề xuất cải thiện)\n\n");
        }

        sb.append("Trân trọng cảm ơn phụ huynh!\n");
        sb.append("Ứng dụng GiaSư Mate\n");

        return sb.toString();
    }

    private void showReportPreviewDialog(Student student, String monthYear, String reportBodyText) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Xem trước Báo cáo Tiến độ")
                .setMessage(reportBodyText)
                .setPositiveButton("Gửi qua Email", (dialog, which) -> sendReportEmail(student, monthYear, reportBodyText))
                .setNeutralButton("Sao chép", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        ClipData clip = ClipData.newPlainText("Báo cáo tiến độ", reportBodyText);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(requireContext(), "Đã sao chép nội dung báo cáo vào bộ nhớ tạm!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void sendReportEmail(Student student, String monthYear, String reportBodyText) {
        String parentEmail = student.getParentEmail();
        if (parentEmail == null || parentEmail.trim().isEmpty()) {
            Toast.makeText(requireContext(), "Học sinh " + student.getFullName() + " chưa có địa chỉ Email phụ huynh", Toast.LENGTH_LONG).show();
            return;
        }

        String emailRecipient = parentEmail.trim();
        String subject = "Báo cáo tiến độ học tập tháng " + monthYear + " – " + student.getFullName();

        String mailtoUriString = "mailto:" + Uri.encode(emailRecipient)
                + "?subject=" + Uri.encode(subject)
                + "&body=" + Uri.encode(reportBodyText);
        Uri mailtoUri = Uri.parse(mailtoUriString);

        Intent intent = new Intent(Intent.ACTION_SENDTO, mailtoUri);
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{emailRecipient});
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, reportBodyText);

        try {
            startActivity(Intent.createChooser(intent, "Gửi báo cáo qua Email..."));
        } catch (ActivityNotFoundException e) {
            showReportEmailFallbackDialog(subject, reportBodyText);
        }
    }

    private void showReportEmailFallbackDialog(String subject, String bodyText) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Báo cáo Tiến độ Học tập")
                .setMessage("Không tìm thấy ứng dụng Email trên thiết bị. Bạn có thể sao chép nội dung dưới đây để gửi cho phụ huynh:\n\n" + bodyText)
                .setPositiveButton("Sao chép nội dung", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        ClipData clip = ClipData.newPlainText("Báo cáo tiến độ", bodyText);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(requireContext(), "Đã sao chép nội dung báo cáo!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void showMonthPickerForReport(MaterialButton btnTarget, String[] currentMonthYearHolder, Runnable onSelected) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_month_year_picker, null, false);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        ImageButton btnPrevYear = dialogView.findViewById(R.id.btnPrevYear);
        ImageButton btnNextYear = dialogView.findViewById(R.id.btnNextYear);
        TextView tvPickerYear = dialogView.findViewById(R.id.tvPickerYear);

        final int[] pickerYear = {selectedReportYear};
        tvPickerYear.setText(String.valueOf(pickerYear[0]));

        btnPrevYear.setOnClickListener(v -> {
            pickerYear[0]--;
            tvPickerYear.setText(String.valueOf(pickerYear[0]));
        });

        btnNextYear.setOnClickListener(v -> {
            pickerYear[0]++;
            tvPickerYear.setText(String.valueOf(pickerYear[0]));
        });

        MaterialButton[] monthButtons = new MaterialButton[12];
        int[] buttonIds = {
                R.id.btnMonth1, R.id.btnMonth2, R.id.btnMonth3, R.id.btnMonth4,
                R.id.btnMonth5, R.id.btnMonth6, R.id.btnMonth7, R.id.btnMonth8,
                R.id.btnMonth9, R.id.btnMonth10, R.id.btnMonth11, R.id.btnMonth12
        };

        for (int i = 0; i < 12; i++) {
            final int monthIndex = i + 1;
            monthButtons[i] = dialogView.findViewById(buttonIds[i]);
            if (monthIndex == selectedReportMonth && pickerYear[0] == selectedReportYear) {
                monthButtons[i].setBackgroundColor(Color.parseColor("#1B365D"));
                monthButtons[i].setTextColor(Color.WHITE);
            }

            monthButtons[i].setOnClickListener(v -> {
                selectedReportYear = pickerYear[0];
                selectedReportMonth = monthIndex;
                currentMonthYearHolder[0] = String.format(Locale.US, "%02d/%d", selectedReportMonth, selectedReportYear);
                btnTarget.setText("Kỳ báo cáo: Tháng " + currentMonthYearHolder[0]);
                dialog.dismiss();
                if (onSelected != null) {
                    onSelected.run();
                }
            });
        }

        dialog.show();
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
