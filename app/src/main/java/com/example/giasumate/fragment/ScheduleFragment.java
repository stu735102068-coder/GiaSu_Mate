package com.example.giasumate.fragment;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.giasumate.AddEditSessionActivity;
import com.example.giasumate.R;
import com.example.giasumate.Session;
import com.example.giasumate.SessionAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.SessionHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleFragment extends Fragment {

    private DatabaseHelper db;
    private Calendar selectedDate;
    private SimpleDateFormat dbDateFormat;
    private SimpleDateFormat displayDateFormat;
    private List<Session> sessions;
    private SessionAdapter adapter;

    private TextView tvMonth;
    private LinearLayout layoutMonthPicker;
    private LinearLayout weekContainer;
    private Spinner spStatus;
    private TextView tvSelectedDate;
    private TextView tvSessionCount;
    private ListView lvSessions;
    private ImageButton btnAddSession;

    private Calendar currentWeekCalendar;
    private String currentFilter = "Tất cả";
    private int tutorId = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_schedule, container, false);

        db = new DatabaseHelper(requireContext());
        Tutor tutor = SessionHelper.getCurrentTutor(requireContext(), db);
        if (tutor != null) {
            tutorId = tutor.getTutor_id();
        }

        dbDateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        displayDateFormat = new SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault());

        currentWeekCalendar = Calendar.getInstance();

        // Nếu ngày hiện tại trước tháng 12/2026, sử dụng ngày làm việc mặc định 07/12/2026
        if (currentWeekCalendar.get(Calendar.YEAR) < 2026) {
            currentWeekCalendar.set(2026, Calendar.DECEMBER, 7);
        }

        selectedDate = (Calendar) currentWeekCalendar.clone();
        sessions = new ArrayList<>();

        anhXa(view);
        xuLySuKien();
        khoiTaoBoLoc();
        khoiTaoDanhSach();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        hienThiLichTuan();
        loadDataFromDB();
    }

    private void anhXa(View view) {
        tvMonth = view.findViewById(R.id.tvMonth);
        layoutMonthPicker = view.findViewById(R.id.layoutMonthPicker);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        tvSessionCount = view.findViewById(R.id.tvSessionCount);
        weekContainer = view.findViewById(R.id.weekContainer);
        spStatus = view.findViewById(R.id.spStatus);
        lvSessions = view.findViewById(R.id.lvSessions);
        btnAddSession = view.findViewById(R.id.btnAddSession);

        View emptyView = view.findViewById(R.id.tvEmpty);
        if (emptyView != null) {
            lvSessions.setEmptyView(emptyView);
        }
    }

    private void khoiTaoDanhSach() {
        adapter = new SessionAdapter(requireContext(), sessions);
        lvSessions.setAdapter(adapter);

        lvSessions.setOnItemClickListener((parent, view, position, id) -> {
            if (sessions != null && position < sessions.size()) {
                Session clickedSession = sessions.get(position);
                Intent intent = new Intent(requireContext(), AddEditSessionActivity.class);
                intent.putExtra("SESSION_ID", clickedSession.getId());
                startActivity(intent);
            }
        });
    }

    private void khoiTaoBoLoc() {
        String[] trangThai = {
                "Tất cả",
                "Sắp tới",
                "Đã dạy",
                "Nghỉ bù"
        };

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                trangThai
        );
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spStatus.setAdapter(statusAdapter);

        spStatus.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentFilter = trangThai[position];
                loadDataFromDB();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void loadDataFromDB() {
        String dateStr = dbDateFormat.format(selectedDate.getTime());
        tvSelectedDate.setText(displayDateFormat.format(selectedDate.getTime()));

        List<Session> result = db.getSessionsByDateAndStatus(tutorId, dateStr, currentFilter);

        sessions.clear();
        if (result != null) {
            sessions.addAll(result);
        }

        if (sessions.isEmpty()) {
            tvSessionCount.setText("0 buổi dạy");
        } else {
            tvSessionCount.setText(sessions.size() + " buổi dạy");
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void hienThiLichTuan() {
        weekContainer.removeAllViews();

        Calendar tempCal = (Calendar) currentWeekCalendar.clone();
        tempCal.setFirstDayOfWeek(Calendar.MONDAY);
        tempCal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        String monthYearStr = "Tháng " + (tempCal.get(Calendar.MONTH) + 1) + ", " + tempCal.get(Calendar.YEAR);
        tvMonth.setText(monthYearStr);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        String[] daysOfWeek = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

        for (int i = 0; i < 7; i++) {
            View dayView = inflater.inflate(R.layout.item_day_calendar, weekContainer, false);
            TextView tvThu = dayView.findViewById(R.id.tvThu);
            TextView tvNgay = dayView.findViewById(R.id.tvNgay);
            View vDayDot = dayView.findViewById(R.id.vDayDot);

            tvThu.setText(daysOfWeek[i]);
            tvNgay.setText(String.format(Locale.getDefault(), "%02d", tempCal.get(Calendar.DAY_OF_MONTH)));

            final Calendar dayCal = (Calendar) tempCal.clone();

            String loopDateStr = dbDateFormat.format(dayCal.getTime());
            List<Session> daySessions = db.getSessionsByDate(tutorId, loopDateStr);
            if (daySessions != null && !daySessions.isEmpty()) {
                vDayDot.setVisibility(View.VISIBLE);
            } else {
                vDayDot.setVisibility(View.INVISIBLE);
            }

            boolean isSelected = isSameDay(dayCal, selectedDate);

            if (isSelected) {
                dayView.setBackgroundResource(R.drawable.bg_selected_day);
                tvThu.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
                tvNgay.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            } else {
                dayView.setBackgroundResource(R.drawable.bg_unselected_day);
                tvThu.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_subtitle));
                tvNgay.setTextColor(ContextCompat.getColor(requireContext(), R.color.navy_text));
            }

            dayView.setOnClickListener(v -> {
                selectedDate = (Calendar) dayCal.clone();
                hienThiLichTuan();
                loadDataFromDB();
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            params.setMargins(2, 0, 2, 0);
            dayView.setLayoutParams(params);

            weekContainer.addView(dayView);
            tempCal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private void xuLySuKien() {
        if (layoutMonthPicker != null) {
            layoutMonthPicker.setOnClickListener(v -> showMonthDatePickerDialog());
        } else if (tvMonth != null) {
            tvMonth.setOnClickListener(v -> showMonthDatePickerDialog());
        }

        btnAddSession.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddEditSessionActivity.class);
            intent.putExtra("SESSION_ID", -1);
            intent.putExtra("SELECTED_DATE", dbDateFormat.format(selectedDate.getTime()));
            startActivity(intent);
        });
    }

    private void showMonthDatePickerDialog() {
        int year = selectedDate.get(Calendar.YEAR);
        int month = selectedDate.get(Calendar.MONTH);
        int day = selectedDate.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    selectedDate.set(Calendar.YEAR, selectedYear);
                    selectedDate.set(Calendar.MONTH, selectedMonth);
                    selectedDate.set(Calendar.DAY_OF_MONTH, selectedDay);

                    currentWeekCalendar.set(Calendar.YEAR, selectedYear);
                    currentWeekCalendar.set(Calendar.MONTH, selectedMonth);
                    currentWeekCalendar.set(Calendar.DAY_OF_MONTH, selectedDay);

                    hienThiLichTuan();
                    loadDataFromDB();
                },
                year, month, day
        );
        dialog.show();
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
}