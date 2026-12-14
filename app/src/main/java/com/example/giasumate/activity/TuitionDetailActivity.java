package com.example.giasumate.activity;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.adapter.TuitionSessionAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TuitionDetailActivity extends AppCompatActivity {

    private DatabaseHelper dbHelper;
    private TuitionSessionAdapter sessionAdapter;

    private TextView tvDetailStudentSubject, tvDetailMonthYear, tvDetailSummaryAmount,
            tvDetailStatusBadge, tvDetailUnitPrice, tvDetailSessionCount, tvDetailGrandTotal;
    private MaterialButton btnDetailConfirmPaid, btnDetailSendEmail;

    private int tutorId = 1;
    private int studentId = -1;
    private String monthYear = "12/2026";

    private Student currentStudent;
    private Tuition currentTuition;
    private List<Session> taughtSessions;

    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tuition_detail);

        tutorId = getIntent().getIntExtra(TuitionActivity.EXTRA_TUTOR_ID, 1);
        studentId = getIntent().getIntExtra(TuitionActivity.EXTRA_STUDENT_ID, -1);
        monthYear = getIntent().getStringExtra(TuitionActivity.EXTRA_MONTH_YEAR);
        if (monthYear == null || monthYear.isEmpty()) {
            monthYear = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());
        }

        dbHelper = new DatabaseHelper(this);

        ImageButton btnBackDetail = findViewById(R.id.btnBackDetail);
        tvDetailStudentSubject = findViewById(R.id.tvDetailStudentSubject);
        tvDetailMonthYear = findViewById(R.id.tvDetailMonthYear);
        tvDetailSummaryAmount = findViewById(R.id.tvDetailSummaryAmount);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailUnitPrice = findViewById(R.id.tvDetailUnitPrice);
        tvDetailSessionCount = findViewById(R.id.tvDetailSessionCount);
        tvDetailGrandTotal = findViewById(R.id.tvDetailGrandTotal);
        btnDetailConfirmPaid = findViewById(R.id.btnDetailConfirmPaid);
        btnDetailSendEmail = findViewById(R.id.btnDetailSendEmail);

        RecyclerView rvSessions = findViewById(R.id.rvTuitionSessions);
        rvSessions.setLayoutManager(new LinearLayoutManager(this));
        sessionAdapter = new TuitionSessionAdapter();
        rvSessions.setAdapter(sessionAdapter);

        btnBackDetail.setOnClickListener(v -> finish());
        btnDetailConfirmPaid.setOnClickListener(v -> confirmPaid());
        btnDetailSendEmail.setOnClickListener(v -> sendStudentEmail());

        loadDetail();
    }

    private void loadDetail() {
        currentStudent = dbHelper.getStudentById(studentId);
        if (currentStudent == null) {
            Toast.makeText(this, "Không tìm thấy hồ sơ học sinh", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        taughtSessions = dbHelper.getTaughtSessionsInMonth(studentId, monthYear);
        int sessionCount = taughtSessions.size();
        double totalAmount = sessionCount * currentStudent.getFeePerSession();

        Tuition existing = dbHelper.getTuitionByStudentAndMonth(studentId, monthYear);
        int isPaid = (existing != null) ? existing.getIsPaid() : 0;
        String paidDate = (existing != null) ? existing.getPaidDate() : null;
        int tuitionId = (existing != null) ? existing.getTuition_id() : 0;

        currentTuition = new Tuition(
                tuitionId, studentId, monthYear, sessionCount, totalAmount, isPaid, paidDate
        );

        sessionAdapter.setData(taughtSessions, currentStudent.getFeePerSession());
        bindViews();
    }

    private void bindViews() {
        tvDetailStudentSubject.setText(currentStudent.getFullName() + " · " + currentStudent.getGradeSubject());
        tvDetailMonthYear.setText("Kỳ " + monthYear);
        tvDetailSummaryAmount.setText(formatMoney(currentTuition.getTotalAmount()) + " - " + currentTuition.getTotalSessions() + " buổi");
        tvDetailUnitPrice.setText(formatMoney(currentStudent.getFeePerSession()) + "/buổi");
        tvDetailSessionCount.setText(currentTuition.getTotalSessions() + " buổi");
        tvDetailGrandTotal.setText(formatMoney(currentTuition.getTotalAmount()));

        if (currentTuition.getIsPaid() == 1) {
            String statusText = "Đã thu";
            if (currentTuition.getPaidDate() != null && !currentTuition.getPaidDate().isEmpty()) {
                statusText += " (" + currentTuition.getPaidDate() + ")";
            }
            tvDetailStatusBadge.setText(statusText);
            tvDetailStatusBadge.setTextColor(Color.parseColor("#137333"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#E6F4EA"));
            btnDetailConfirmPaid.setVisibility(View.GONE);
        } else {
            tvDetailStatusBadge.setText("Chưa thu");
            tvDetailStatusBadge.setTextColor(Color.parseColor("#B06000"));
            tvDetailStatusBadge.setBackgroundColor(Color.parseColor("#FEF7E0"));
            btnDetailConfirmPaid.setVisibility(View.VISIBLE);
        }
    }

    private void confirmPaid() {
        if (currentTuition == null || currentTuition.getIsPaid() == 1) return;

        String today = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        currentTuition.setIsPaid(1);
        currentTuition.setPaidDate(today);
        long rowId = dbHelper.insertOrUpdateTuition(currentTuition);
        if (currentTuition.getTuition_id() == 0 && rowId > 0) {
            currentTuition.setTuition_id((int) rowId);
        }

        Toast.makeText(this, "Đã xác nhận thu tiền học phí", Toast.LENGTH_SHORT).show();
        bindViews();
    }

    private void sendStudentEmail() {
        String parentEmail = currentStudent.getParentEmail();
        if (parentEmail == null || parentEmail.trim().isEmpty()) {
            Toast.makeText(this, "Học sinh chưa có địa chỉ Email phụ huynh", Toast.LENGTH_LONG).show();
            return;
        }

        StringBuilder body = new StringBuilder();
        body.append("Kính gửi phụ huynh học sinh ").append(currentStudent.getFullName()).append(",\n\n")
                .append("Bảng kê chi tiết học phí kỳ ").append(monthYear)
                .append(" - Môn/Lớp: ").append(currentStudent.getGradeSubject()).append("\n");

        for (int i = 0; i < taughtSessions.size(); i++) {
            Session s = taughtSessions.get(i);
            body.append("- Buổi ").append(i + 1).append(": ").append(s.getSessionDate())
                    .append(" (").append(s.getStartTime()).append(" - ").append(s.getEndTime()).append(") - ")
                    .append(formatMoney(currentStudent.getFeePerSession())).append("\n");
        }

        body.append("\nTổng cộng: ").append(formatMoney(currentTuition.getTotalAmount()))
                .append("\nTrạng thái: ").append(currentTuition.getIsPaid() == 1 ? "Đã thu" : "Chưa thu");

        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(parentEmail.trim())));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Chi tiết học phí kỳ " + monthYear + " - " + currentStudent.getFullName());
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