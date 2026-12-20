package com.example.giasumate;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ScheduleActivity extends AppCompatActivity {

    // 7.2. Khai báo các biến
    private DatabaseHelper db;                   // Đối tượng dùng để truy cập cơ sở dữ liệu chung
    private Calendar selectedDate;               // Lưu ngày mà người dùng đang chọn, mặc định là ngày hiện tại
    private SimpleDateFormat dbDateFormat;       // Chuyển ngày được chọn sang định dạng dùng để truy vấn SQLite
    private SimpleDateFormat displayDateFormat;  // Định dạng hiển thị tiêu đề ngày
    private List<Session> sessions;              // Chứa danh sách các buổi dạy
    private SessionAdapter adapter;              // Liên kết danh sách dữ liệu với ListView

    // Khai báo các ánh xạ thành phần UI
    private TextView tvMonth;
    private Button btnPrevious;
    private Button btnNext;
    private Button btnToday;
    private LinearLayout weekContainer;
    private Spinner spStatus;
    private TextView tvSelectedDate;
    private TextView tvSessionCount;
    private ListView lvSessions;
    private ImageButton btnAddSession;           // ImageButton có biểu tượng dấu cộng (ID: btnAddSession)

    private Calendar currentWeekCalendar;
    private String currentFilter = "Tất cả";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_schedule);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainScheduleLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Khởi tạo cơ sở dữ liệu
        db = new DatabaseHelper(this);

        // 2. Khởi tạo định dạng ngày truy vấn SQLite
        dbDateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        displayDateFormat = new SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.getDefault());

        // 3. Khởi tạo ngày đang chọn (Mặc định ngày 07/12/2026)
        currentWeekCalendar = Calendar.getInstance();
        currentWeekCalendar.set(2026, Calendar.DECEMBER, 7);
        selectedDate = (Calendar) currentWeekCalendar.clone();
        sessions = new ArrayList<>();

        // 4. Gọi 7.3. Khởi tạo hàm ánh xạ anhXa()
        anhXa();

        // 5. Gọi 7.8. Lập trình xử lý các sự kiện xuLySuKien()
        xuLySuKien();

        // 6. Gọi 7.5. Khởi tạo bộ lọc trạng thái khoiTaoBoLoc()
        khoiTaoBoLoc();

        // 7. Gọi 7.7. Hiển thị lịch theo tuần hienThiLichTuan()
        hienThiLichTuan();

        // 8. Gọi 7.4. Khởi tạo ListView và Adapter
        khoiTaoDanhSach();

        // 9. Tải dữ liệu ban đầu từ SQLite
        loadDataFromDB();
    }

    /**
     * 7.9. Xây dựng hàm cập nhật giao diện khi quay lại màn hình từ Activity khác (vòng đời onResume)
     */
    @Override
    protected void onResume() {
        super.onResume();
        hienThiLichTuan();
        loadDataFromDB();
    }

    /**
     * 7.3. Khởi tạo hàm ánh xạ
     */
    private void anhXa() {
        tvMonth = findViewById(R.id.tvMonth);

        tvSelectedDate = findViewById(R.id.tvSelectedDate);

        tvSessionCount = findViewById(R.id.tvSessionCount);

        btnToday = findViewById(R.id.btnToday);

        btnPrevious = findViewById(R.id.btnPrevious);

        btnNext = findViewById(R.id.btnNext);

        weekContainer = findViewById(R.id.weekContainer);

        spStatus = findViewById(R.id.spStatus);

        lvSessions = findViewById(R.id.lvSessions);

        btnAddSession = findViewById(R.id.btnAddSession);

        lvSessions.setEmptyView(findViewById(R.id.tvEmpty));
    }

    /**
     * 7.4. Khởi tạo ListView và Adapter
     */
    private void khoiTaoDanhSach() {

        adapter = new SessionAdapter(this, sessions);

        lvSessions.setAdapter(adapter);

        // Sự kiện nhấn vào một buổi dạy trong ListView để chuyển sang chế độ Sửa
        lvSessions.setOnItemClickListener((parent, view, position, id) -> {
            if (sessions != null && position < sessions.size()) {
                Session clickedSession = sessions.get(position);
                Intent intent = new Intent(ScheduleActivity.this, AddEditSessionActivity.class);
                intent.putExtra("SESSION_ID", clickedSession.getId());
                startActivity(intent);
            }
        });
    }

    /**
     * 7.5. Khởi tạo bộ lọc trạng thái
     */
    private void khoiTaoBoLoc() {

        String[] trangThai = {

                "Tất cả",
                "Sắp tới",
                "Đã dạy",
                "Nghỉ bù"
        };

        ArrayAdapter<String> statusAdapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        trangThai
                );

        statusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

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

    /**
     * 7.6. Lập trình hàm tải dữ liệu từ SQLite
     */
    private void loadDataFromDB() {
        String dateStr = dbDateFormat.format(selectedDate.getTime());
        tvSelectedDate.setText(displayDateFormat.format(selectedDate.getTime()));

        List<Session> result = db.getSessionsByDateAndStatus(dateStr, currentFilter);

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

    /**
     * 7.7. Lập trình chức năng hiển thị lịch theo tuần
     */
    private void hienThiLichTuan() {
        weekContainer.removeAllViews();

        Calendar tempCal = (Calendar) currentWeekCalendar.clone();
        tempCal.setFirstDayOfWeek(Calendar.MONDAY);
        tempCal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);

        String monthYearStr = "Tháng " + (tempCal.get(Calendar.MONTH) + 1) + ", " + tempCal.get(Calendar.YEAR);
        tvMonth.setText(monthYearStr);

        LayoutInflater inflater = LayoutInflater.from(this);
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
            List<Session> daySessions = db.getSessionsByDate(loopDateStr);
            if (daySessions != null && !daySessions.isEmpty()) {
                vDayDot.setVisibility(View.VISIBLE);
            } else {
                vDayDot.setVisibility(View.INVISIBLE);
            }

            boolean isSelected = isSameDay(dayCal, selectedDate);

            if (isSelected) {
                dayView.setBackgroundResource(R.drawable.bg_selected_day);
                tvThu.setTextColor(ContextCompat.getColor(this, R.color.white));
                tvNgay.setTextColor(ContextCompat.getColor(this, R.color.white));
            } else {
                dayView.setBackgroundResource(R.drawable.bg_unselected_day);
                tvThu.setTextColor(ContextCompat.getColor(this, R.color.gray_subtitle));
                tvNgay.setTextColor(ContextCompat.getColor(this, R.color.navy_text));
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

    /**
     * 7.8. Lập trình xử lý các sự kiện tương tác
     */
    private void xuLySuKien() {

        btnPrevious.setOnClickListener(v -> {
            currentWeekCalendar.add(Calendar.DAY_OF_YEAR, -7);
            selectedDate.add(Calendar.DAY_OF_YEAR, -7);
            hienThiLichTuan();
            loadDataFromDB();
        });

        btnNext.setOnClickListener(v -> {
            currentWeekCalendar.add(Calendar.DAY_OF_YEAR, 7);
            selectedDate.add(Calendar.DAY_OF_YEAR, 7);
            hienThiLichTuan();
            loadDataFromDB();
        });

        btnToday.setOnClickListener(v -> {
            currentWeekCalendar.set(2026, Calendar.DECEMBER, 7);
            selectedDate = (Calendar) currentWeekCalendar.clone();
            hienThiLichTuan();
            loadDataFromDB();
        });

        // Bổ sung nút ImageButton btnAddSession ở góc trên bên phải để mở AddEditSessionActivity ở chế độ Thêm mới
        btnAddSession.setOnClickListener(v -> {
            Intent intent = new Intent(ScheduleActivity.this, AddEditSessionActivity.class);
            intent.putExtra("SESSION_ID", -1);
            intent.putExtra("SELECTED_DATE", dbDateFormat.format(selectedDate.getTime()));
            startActivity(intent);
        });
    }

    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
}