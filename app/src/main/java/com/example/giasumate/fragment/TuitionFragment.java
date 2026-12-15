package com.example.giasumate.fragment;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.activity.TuitionActivity;
import com.example.giasumate.activity.TuitionDetailActivity;
import com.example.giasumate.adapter.TuitionAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.SessionHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TuitionFragment extends Fragment {

    private DatabaseHelper dbHelper;
    private TuitionAdapter adapter;

    private MaterialButton btnSelectMonthYear;
    private TabLayout tabFilterStatus;
    private TextView tvTotalPaid, tvTotalUnpaid, tvStudentCount;
    private MaterialButton btnSendTuitionEmail;

    private int tutorId = -1;
    private int selectedYear = 2026;
    private int selectedMonth = 12; // 1-based (1..12)
    private String selectedMonthYear = "12/2026";
    private int filterMode = 0; // 0: Tất cả, 1: Chưa thu, 2: Đã thu

    private final List<TuitionAdapter.TuitionItem> allMonthItems = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_tuition, container, false);

        dbHelper = new DatabaseHelper(requireContext());
        Tutor currentTutor = SessionHelper.getCurrentTutor(requireContext(), dbHelper);
        if (currentTutor != null) {
            tutorId = currentTutor.getTutor_id();
        }

        // Khởi tạo tháng năm hiện tại
        Calendar cal = Calendar.getInstance();
        selectedYear = cal.get(Calendar.YEAR);
        selectedMonth = cal.get(Calendar.MONTH) + 1;
        updateMonthYearString();

        btnSelectMonthYear = view.findViewById(R.id.btnSelectMonthYear);
        tabFilterStatus = view.findViewById(R.id.tabFilterStatus);
        tvTotalPaid = view.findViewById(R.id.tvTotalPaid);
        tvTotalUnpaid = view.findViewById(R.id.tvTotalUnpaid);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        btnSendTuitionEmail = view.findViewById(R.id.btnSendTuitionEmail);

        RecyclerView rvTuitionList = view.findViewById(R.id.rvTuitionList);
        rvTuitionList.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new TuitionAdapter(new TuitionAdapter.OnTuitionActionListener() {
            @Override
            public void onItemClick(TuitionAdapter.TuitionItem item) {
                Intent intent = new Intent(requireContext(), TuitionDetailActivity.class);
                intent.putExtra(TuitionActivity.EXTRA_TUTOR_ID, tutorId);
                intent.putExtra(TuitionActivity.EXTRA_STUDENT_ID, item.student.getStudent_id());
                intent.putExtra(TuitionActivity.EXTRA_MONTH_YEAR, selectedMonthYear);
                startActivity(intent);
            }

            @Override
            public void onConfirmPaidClick(TuitionAdapter.TuitionItem item) {
                markAsPaid(item);
            }
        });
        rvTuitionList.setAdapter(adapter);

        btnSelectMonthYear.setText("Kỳ học phí: Tháng " + selectedMonthYear);
        btnSelectMonthYear.setOnClickListener(v -> showMonthYearPickerDialog());

        setupFilterTabs();
        btnSendTuitionEmail.setOnClickListener(v -> showStudentPickerForEmail());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTuitionData();
    }

    private void updateMonthYearString() {
        selectedMonthYear = String.format(Locale.US, "%02d/%d", selectedMonth, selectedYear);
    }

    private void showMonthYearPickerDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_month_year_picker, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .create();

        ImageButton btnPrevYear = dialogView.findViewById(R.id.btnPrevYear);
        ImageButton btnNextYear = dialogView.findViewById(R.id.btnNextYear);
        TextView tvPickerYear = dialogView.findViewById(R.id.tvPickerYear);

        final int[] pickerYear = {selectedYear};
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
            if (monthIndex == selectedMonth && pickerYear[0] == selectedYear) {
                monthButtons[i].setBackgroundColor(Color.parseColor("#1E3A5F"));
                monthButtons[i].setTextColor(Color.WHITE);
            }

            monthButtons[i].setOnClickListener(v -> {
                selectedYear = pickerYear[0];
                selectedMonth = monthIndex;
                updateMonthYearString();

                btnSelectMonthYear.setText("Kỳ học phí: Tháng " + selectedMonthYear);
                dialog.dismiss();
                loadTuitionData();
            });
        }

        dialog.show();
    }

    private void setupFilterTabs() {
        tabFilterStatus.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                filterMode = tab.getPosition();
                applyFilterAndStats();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadTuitionData() {
        allMonthItems.clear();
        if (tutorId <= 0) return;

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

        Toast.makeText(requireContext(), "Đã xác nhận thu học phí cho " + item.student.getFullName(), Toast.LENGTH_SHORT).show();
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

    private void showStudentPickerForEmail() {
        if (allMonthItems.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có học sinh nào trong kỳ " + selectedMonthYear, Toast.LENGTH_SHORT).show();
            return;
        }

        String[] labels = new String[allMonthItems.size()];
        for (int i = 0; i < allMonthItems.size(); i++) {
            Student s = allMonthItems.get(i).student;
            String emailStatus = (s.getParentEmail() != null && !s.getParentEmail().trim().isEmpty())
                    ? s.getParentEmail()
                    : "Chưa có Email";
            labels[i] = s.getFullName() + " (" + emailStatus + ")";
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Chọn học sinh để gửi thông báo học phí")
                .setItems(labels, (dialog, which) -> {
                    TuitionAdapter.TuitionItem selected = allMonthItems.get(which);
                    Intent intent = new Intent(requireContext(), TuitionDetailActivity.class);
                    intent.putExtra(TuitionActivity.EXTRA_TUTOR_ID, tutorId);
                    intent.putExtra(TuitionActivity.EXTRA_STUDENT_ID, selected.student.getStudent_id());
                    intent.putExtra(TuitionActivity.EXTRA_MONTH_YEAR, selectedMonthYear);
                    startActivity(intent);
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String formatMoney(double amount) {
        return currencyFormat.format(Math.round(amount)) + "đ";
    }
}
