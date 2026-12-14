package com.example.giasumate.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.adapter.TuitionAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TuitionActivity extends AppCompatActivity {

    public static final String EXTRA_TUTOR_ID = "extra_tutor_id";
    public static final String EXTRA_STUDENT_ID = "extra_student_id";
    public static final String EXTRA_MONTH_YEAR = "extra_month_year";

    private DatabaseHelper dbHelper;
    private TuitionAdapter adapter;

    private Spinner spinnerMonthYear;
    private TabLayout tabFilterStatus;
    private TextView tvTotalPaid, tvTotalUnpaid, tvStudentCount;
    private MaterialButton btnSendTuitionEmail;

    private int tutorId = 1;
    private String selectedMonthYear = "12/2026";
    private int filterMode = 0; // 0: Tất cả, 1: Chưa thu, 2: Đã thu

    private final List<TuitionAdapter.TuitionItem> allMonthItems = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tuition);

        tutorId = getIntent().getIntExtra(EXTRA_TUTOR_ID, 1);
        dbHelper = new DatabaseHelper(this);

        spinnerMonthYear = findViewById(R.id.spinnerMonthYear);
        tabFilterStatus = findViewById(R.id.tabFilterStatus);
        tvTotalPaid = findViewById(R.id.tvTotalPaid);
        tvTotalUnpaid = findViewById(R.id.tvTotalUnpaid);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        btnSendTuitionEmail = findViewById(R.id.btnSendTuitionEmail);

        RecyclerView rvTuitionList = findViewById(R.id.rvTuitionList);
        rvTuitionList.setLayoutManager(new LinearLayoutManager(this));

        adapter = new TuitionAdapter(new TuitionAdapter.OnTuitionActionListener() {
            @Override
            public void onItemClick(TuitionAdapter.TuitionItem item) {
                Intent intent = new Intent(TuitionActivity.this, TuitionDetailActivity.class);
                intent.putExtra(EXTRA_TUTOR_ID, tutorId);
                intent.putExtra(EXTRA_STUDENT_ID, item.student.getStudent_id());
                intent.putExtra(EXTRA_MONTH_YEAR, selectedMonthYear);
                startActivity(intent);
            }

            @Override
            public void onConfirmPaidClick(TuitionAdapter.TuitionItem item) {
                markAsPaid(item);
            }
        });
        rvTuitionList.setAdapter(adapter);

        setupMonthSpinner();
        setupFilterTabs();
        btnSendTuitionEmail.setOnClickListener(v -> sendParentEmailsForSelectedMonth());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTuitionData();
    }

    private void setupMonthSpinner() {
        List<String> months = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        for (int i = -6; i <= 3; i++) {
            Calendar temp = (Calendar) cal.clone();
            temp.add(Calendar.MONTH, i);
            months.add(sdf.format(temp.getTime()));
        }
        String currentMonth = sdf.format(cal.getTime());
        if (!months.contains(currentMonth)) {
            months.add(currentMonth);
        }

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, months
        );
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonthYear.setAdapter(monthAdapter);

        int defaultIndex = months.indexOf(currentMonth);
        if (defaultIndex >= 0) {
            spinnerMonthYear.setSelection(defaultIndex);
            selectedMonthYear = currentMonth;
        } else if (!months.isEmpty()) {
            selectedMonthYear = months.get(0);
        }

        spinnerMonthYear.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonthYear = months.get(position);
                loadTuitionData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupFilterTabs() {
        tabFilterStatus.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                filterMode = tab.getPosition();
                applyFilterAndStats();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    private void loadTuitionData() {
        allMonthItems.clear();
        List<Student> students = dbHelper.getStudentsByTutor(tutorId);

        for (Student s : students) {
            int taughtCount = dbHelper.countTaughtSessionsInMonth(s.getStudent_id(), selectedMonthYear);
            double calculatedAmount = taughtCount * s.getFeePerSession();

            Tuition existing = dbHelper.getTuitionByStudentAndMonth(s.getStudent_id(), selectedMonthYear);
            int isPaid = (existing != null) ? existing.getIsPaid() : 0;
            String paidDate = (existing != null) ? existing.getPaidDate() : null;
            int tuitionId = (existing != null) ? existing.getTuition_id() : 0;

            Tuition synced = new Tuition(
                    tuitionId,
                    s.getStudent_id(),
                    selectedMonthYear,
                    taughtCount,
                    calculatedAmount,
                    isPaid,
                    paidDate
            );

            // Đồng bộ tổng hợp tháng vào bảng Tuition nếu có thay đổi buổi học
            if (existing == null
                    || existing.getTotalSessions() != taughtCount
                    || Double.compare(existing.getTotalAmount(), calculatedAmount) != 0) {
                long rowId = dbHelper.insertOrUpdateTuition(synced);
                if (tuitionId == 0 && rowId > 0) {
                    synced.setTuition_id((int) rowId);
                }
            }

            allMonthItems.add(new TuitionAdapter.TuitionItem(s, synced));
        }

        applyFilterAndStats();
    }

    private void markAsPaid(TuitionAdapter.TuitionItem item) {
        if (item.tuition.getIsPaid() == 1) return;

        String today = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        item.tuition.setIsPaid(1);
        item.tuition.setPaidDate(today);
        dbHelper.insertOrUpdateTuition(item.tuition);

        Toast.makeText(this, "Đã xác nhận thu học phí cho " + item.student.getFullName(), Toast.LENGTH_SHORT).show();
        applyFilterAndStats();
    }

    private void applyFilterAndStats() {
        double sumPaid = 0;
        double sumUnpaid = 0;
        List<TuitionAdapter.TuitionItem> filtered = new ArrayList<>();

        for (TuitionAdapter.TuitionItem item : allMonthItems) {
            double amt = item.tuition.getTotalAmount();
            boolean paid = item.tuition.getIsPaid() == 1;
            if (paid) {
                sumPaid += amt;
            } else {
                sumUnpaid += amt;
            }

            if (filterMode == 0 || (filterMode == 1 && !paid) || (filterMode == 2 && paid)) {
                filtered.add(item);
            }
        }

        tvTotalPaid.setText(formatMoney(sumPaid));
        tvTotalUnpaid.setText(formatMoney(sumUnpaid));
        tvStudentCount.setText(filtered.size() + " học sinh");
        adapter.setItems(filtered);
    }

    private void sendParentEmailsForSelectedMonth() {
        if (allMonthItems.isEmpty()) {
            Toast.makeText(this, "Chưa có dữ liệu học phí trong kỳ " + selectedMonthYear, Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> recipients = new ArrayList<>();
        StringBuilder body = new StringBuilder();
        body.append("THÔNG BÁO HỌC PHÍ KỲ ").append(selectedMonthYear).append("\n\n");

        List<Session> allSessions = dbHelper.getSessionsByTutor(tutorId);
        List<Homework> allHomeworks = dbHelper.getHomeworksByTutor(tutorId);

        for (TuitionAdapter.TuitionItem item : allMonthItems) {
            Student s = item.student;
            Tuition t = item.tuition;

            if (s.getParentEmail() != null && !s.getParentEmail().trim().isEmpty()) {
                String email = s.getParentEmail().trim();
                if (!recipients.contains(email)) {
                    recipients.add(email);
                }
            }

            body.append("- Học sinh: ").append(s.getFullName())
                    .append(" (").append(s.getGradeSubject()).append(")\n")
                    .append("  Số buổi đã dạy: ").append(t.getTotalSessions())
                    .append(" | Học phí: ").append(formatMoney(t.getTotalAmount()))
                    .append(" | Trạng thái: ").append(t.getIsPaid() == 1 ? "Đã thu" : "Chưa thu").append("\n");

            int upcomingCount = 0;
            int attendedCount = 0;
            for (Session ses : allSessions) {
                if (ses.getStudentId() == s.getStudent_id()) {
                    if ("Sắp tới".equalsIgnoreCase(ses.getStatus())) upcomingCount++;
                    if ("Đã dạy".equalsIgnoreCase(ses.getStatus())) attendedCount++;
                }
            }

            int hwCount = 0;
            double scoreSum = 0;
            int scoredCount = 0;
            for (Homework hw : allHomeworks) {
                if (hw.getStudentId() == s.getStudent_id()) {
                    hwCount++;
                    if (hw.getScore() > 0) {
                        scoreSum += hw.getScore();
                        scoredCount++;
                    }
                }
            }

            body.append("  Buổi đã điểm danh: ").append(attendedCount)
                    .append(" | Buổi sắp tới: ").append(upcomingCount)
                    .append(" | Bài tập: ").append(hwCount);
            if (scoredCount > 0) {
                body.append(" (ĐTB: ").append(String.format(Locale.getDefault(), "%.1f", scoreSum / scoredCount)).append(")");
            }
            body.append("\n\n");
        }

        if (recipients.isEmpty()) {
            Toast.makeText(this, "Hồ sơ học sinh chưa nhập Email phụ huynh", Toast.LENGTH_LONG).show();
            return;
        }

        String mailtoUri = "mailto:" + Uri.encode(recipients.get(0));
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse(mailtoUri));
        if (recipients.size() > 1) {
            intent.putExtra(Intent.EXTRA_EMAIL, recipients.toArray(new String[0]));
        }
        intent.putExtra(Intent.EXTRA_SUBJECT, "Thông báo học phí tháng " + selectedMonthYear);
        intent.putExtra(Intent.EXTRA_TEXT, body.toString());

        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, "Không tìm thấy ứng dụng Email trên thiết bị", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatMoney(double amount) {
        return currencyFormat.format(Math.round(amount)) + "đ";
    }
}