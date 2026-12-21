package com.example.giasumate;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddEditSessionActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private FirebaseSyncHelperManager firebaseSync; // Quản lý đồng bộ Firebase

    private TextView btnBack;
    private TextView tvTitle;
    private Spinner spStudent;
    private TextView btnDate;
    private TextView btnStartTime;
    private TextView btnEndTime;
    private EditText edtSubject;
    private EditText edtAddress;
    private EditText edtNote;
    private Button btnAttendance;
    private Button btnSave;
    private Button btnDelete;

    private List<String> studentList;
    private ArrayAdapter<String> studentAdapter;
    private String selectedStudentName = "";

    private int sessionId = -1;
    private Session currentSession = null;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit_session);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.mainAddEditLayout), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new DatabaseHelper(this);
        firebaseSync = new FirebaseSyncHelperManager(this);

        if (getIntent().hasExtra("SESSION_ID")) {
            sessionId = getIntent().getIntExtra("SESSION_ID", -1);
        }

        anhXa();
        setupStudentSpinner();
        setupDatePicker();
        setupTimePickers();
        checkAddOrEditMode();
        setupSaveAndDeleteButtons();
    }

    private void anhXa() {
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        spStudent = findViewById(R.id.spStudent);
        btnDate = findViewById(R.id.btnDate);
        btnStartTime = findViewById(R.id.btnStartTime);
        btnEndTime = findViewById(R.id.btnEndTime);
        edtSubject = findViewById(R.id.edtSubject);
        edtAddress = findViewById(R.id.edtAddress);
        edtNote = findViewById(R.id.edtNote);
        btnAttendance = findViewById(R.id.btnAttendance);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);

        btnBack.setOnClickListener(v -> finish());
    }

    private void setupStudentSpinner() {
        studentList = new ArrayList<>();
        studentList.add("Trần Minh Anh");
        studentList.add("Nguyễn Văn An");
        studentList.add("Lê Hoàng Nam");
        studentList.add("Phạm Thu Hà");
        studentList.add("Đỗ Mai Phương");

        if (studentList.isEmpty()) {
            Toast.makeText(this, "Chưa có danh sách học sinh. Vui lòng thêm học sinh trước!", Toast.LENGTH_LONG).show();
            btnSave.setEnabled(false);
            return;
        }

        studentAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, studentList);
        studentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spStudent.setAdapter(studentAdapter);

        spStudent.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedStudentName = studentList.get(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupDatePicker() {
        btnDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();

            String currentText = btnDate.getText().toString().trim();
            if (!currentText.isEmpty()) {
                try {
                    java.util.Date parsed = dateFormat.parse(currentText);
                    if (parsed != null) {
                        calendar.setTime(parsed);
                    }
                } catch (Exception e) {
                    calendar.set(2026, Calendar.DECEMBER, 7);
                }
            }

            int year = calendar.get(Calendar.YEAR);
            int month = calendar.get(Calendar.MONTH);
            int day = calendar.get(Calendar.DAY_OF_MONTH);

            DatePickerDialog datePickerDialog = new DatePickerDialog(
                    AddEditSessionActivity.this,
                    (view, selectedYear, selectedMonth, selectedDay) -> {
                        Calendar selectedCal = Calendar.getInstance();
                        selectedCal.set(selectedYear, selectedMonth, selectedDay);

                        btnDate.setText(dateFormat.format(selectedCal.getTime()));
                    },
                    year, month, day
            );

            datePickerDialog.show();
        });
    }

    private void setupTimePickers() {
        btnStartTime.setOnClickListener(v -> showTimePickerDialog(btnStartTime, 15, 0));
        btnEndTime.setOnClickListener(v -> showTimePickerDialog(btnEndTime, 16, 30));
    }

    private void showTimePickerDialog(TextView targetTextView, int defaultHour, int defaultMinute) {
        int hour = defaultHour;
        int minute = defaultMinute;

        String currentText = targetTextView.getText().toString().trim();
        if (currentText.contains(":")) {
            try {
                String[] parts = currentText.split(":");
                hour = Integer.parseInt(parts[0].trim());
                minute = Integer.parseInt(parts[1].trim());
            } catch (Exception ignored) {
            }
        }

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                AddEditSessionActivity.this,
                (view, hourOfDay, minuteOfHour) -> {
                    String formattedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                    targetTextView.setText(formattedTime);
                },
                hour,
                minute,
                true
        );

        timePickerDialog.show();
    }

    private boolean kiemTraDuLieuDauVao() {
        String student = spStudent.getSelectedItem() != null ? spStudent.getSelectedItem().toString().trim() : "";
        String date = btnDate.getText().toString().trim();
        String startTime = btnStartTime.getText().toString().trim();
        String endTime = btnEndTime.getText().toString().trim();
        String subject = edtSubject.getText().toString().trim();

        if (student.isEmpty()) {
            hienThongBaoLoi("Chưa chọn học sinh. Vui lòng chọn học sinh!");
            return false;
        }

        if (date.isEmpty()) {
            hienThongBaoLoi("Chưa chọn ngày dạy. Vui lòng chọn ngày!");
            return false;
        }

        if (startTime.isEmpty()) {
            hienThongBaoLoi("Chưa chọn giờ bắt đầu. Vui lòng chọn giờ bắt đầu!");
            return false;
        }

        if (endTime.isEmpty()) {
            hienThongBaoLoi("Chưa chọn giờ kết thúc. Vui lòng chọn giờ kết thúc!");
            return false;
        }

        if (subject.isEmpty()) {
            hienThongBaoLoi("Vui lòng nhập tên môn học!");
            return false;
        }

        if (!isStartTimeBeforeEndTime(startTime, endTime)) {
            hienThongBaoLoi("Giờ bắt đầu phải nhỏ hơn giờ kết thúc!");
            return false;
        }

        return true;
    }

    private boolean isStartTimeBeforeEndTime(String startTimeStr, String endTimeStr) {
        try {
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            java.util.Date start = timeFormat.parse(startTimeStr);
            java.util.Date end = timeFormat.parse(endTimeStr);
            return start != null && end != null && start.before(end);
        } catch (Exception e) {
            return false;
        }
    }

    private void hienThongBaoLoi(String thongBao) {
        new AlertDialog.Builder(this)
                .setTitle("Cảnh báo dữ liệu")
                .setMessage(thongBao)
                .setPositiveButton("Đồng ý", null)
                .show();
    }

    private void hienCanhBaoTrungLich() {
        new AlertDialog.Builder(this)
                .setTitle("Cảnh báo trùng lịch dạy")
                .setMessage("Buổi dạy bạn vừa chọn bị trùng khung giờ với buổi dạy đã tồn tại.")
                .setPositiveButton("Chỉnh sửa lại", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show();
    }

    private void showDeleteDialog() {
        String message = "Bạn có chắc chắn muốn xóa buổi dạy";
        if (currentSession != null) {
            message += " " + currentSession.getSubject() + " ngày " + currentSession.getDate();
        }
        message += " không?";

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa buổi dạy")
                .setMessage(message)
                .setPositiveButton("Xóa", (dialog, which) -> {
                    if (sessionId != -1) {
                        int rows = db.deleteSession(sessionId);
                        if (rows > 0) {
                            firebaseSync.syncDelete(sessionId, new FirebaseSyncHelperManager.SyncCallback() {
                                @Override
                                public void onSuccess() {
                                    Toast.makeText(AddEditSessionActivity.this, "Đã xóa buổi học & đồng bộ Firebase!", Toast.LENGTH_SHORT).show();
                                    finish();
                                }

                                @Override
                                public void onFailure(String errorMsg) {
                                    Toast.makeText(AddEditSessionActivity.this, "Đã xóa SQLite (Lỗi Firebase: " + errorMsg + ")", Toast.LENGTH_SHORT).show();
                                    finish();
                                }
                            });
                        } else {
                            Toast.makeText(AddEditSessionActivity.this, "Xóa thất bại!", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Hủy", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Bước 11: Mở AlertDialog điểm danh, xem lại và chỉnh sửa nội dung bài giảng, nhận xét
     */
    private void showAttendanceDialog() {
        LayoutInflater inflater = LayoutInflater.from(this);
        View dialogView = inflater.inflate(R.layout.dialog_attendance, null);

        RadioButton rbCompleted = dialogView.findViewById(R.id.rbCompleted);
        RadioButton rbMakeup = dialogView.findViewById(R.id.rbMakeup);
        EditText edtLessonContent = dialogView.findViewById(R.id.edtLessonContent);
        EditText edtFeedback = dialogView.findViewById(R.id.edtFeedback);

        // Nạp và hiển thị đầy đủ dữ liệu đã lưu từ SQLite
        if (currentSession != null) {
            if ("Nghỉ bù".equalsIgnoreCase(currentSession.getStatus())) {
                rbMakeup.setChecked(true);
            } else {
                rbCompleted.setChecked(true);
            }

            // Xử lý trường hợp buổi dạy đã có hoặc chưa có nội dung bài giảng
            if (currentSession.getLessonContent() != null && !currentSession.getLessonContent().isEmpty()) {
                edtLessonContent.setText(currentSession.getLessonContent());
            } else {
                edtLessonContent.setHint("Chưa có nội dung bài giảng...");
            }

            // Xử lý trường hợp buổi dạy đã có hoặc chưa có nhận xét
            if (currentSession.getFeedback() != null && !currentSession.getFeedback().isEmpty()) {
                edtFeedback.setText(currentSession.getFeedback());
            } else {
                edtFeedback.setHint("Chưa có nhận xét học sinh...");
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setView(dialogView);
        builder.setTitle("Điểm danh & Nhận xét buổi dạy");

        builder.setPositiveButton("Lưu", null);
        builder.setNegativeButton("Hủy", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newStatus = rbMakeup.isChecked() ? "Nghỉ bù" : "Đã dạy";
            String lessonContent = edtLessonContent.getText().toString().trim();
            String feedback = edtFeedback.getText().toString().trim();

            if ("Đã dạy".equals(newStatus) && lessonContent.isEmpty()) {
                Toast.makeText(AddEditSessionActivity.this, "Vui lòng nhập nội dung bài giảng cho buổi đã dạy!", Toast.LENGTH_SHORT).show();
                return;
            }

            if (sessionId != -1) {
                int rows = db.updateSessionAttendance(sessionId, newStatus, lessonContent, feedback);

                if (rows > 0) {
                    if (currentSession != null) {
                        currentSession.setStatus(newStatus);
                        currentSession.setLessonContent(lessonContent);
                        currentSession.setFeedback(feedback);
                    }

                    Session syncTarget = currentSession != null ? currentSession : new Session(sessionId, "", "", "", "", "", "", newStatus, lessonContent, feedback);
                    firebaseSync.syncUpdate(syncTarget, new FirebaseSyncHelperManager.SyncCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(AddEditSessionActivity.this, "Đã điểm danh (" + newStatus + ") & cập nhật thành công!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            finish();
                        }

                        @Override
                        public void onFailure(String errorMsg) {
                            Toast.makeText(AddEditSessionActivity.this, "Đã lưu SQLite (Chờ đồng bộ Firebase)", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            finish();
                        }
                    });
                } else {
                    Toast.makeText(AddEditSessionActivity.this, "Cập nhật thất bại!", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void setupSaveAndDeleteButtons() {
        btnAttendance.setOnClickListener(v -> showAttendanceDialog());

        btnSave.setOnClickListener(v -> {
            if (!kiemTraDuLieuDauVao()) {
                return;
            }

            String date = btnDate.getText().toString().trim();
            String startTime = btnStartTime.getText().toString().trim();
            String endTime = btnEndTime.getText().toString().trim();
            String subject = edtSubject.getText().toString().trim();
            String address = edtAddress.getText().toString().trim();
            String student = spStudent.getSelectedItem() != null ? spStudent.getSelectedItem().toString() : "";

            boolean isConflict = db.hasScheduleConflict(date, startTime, endTime, sessionId);

            if (isConflict) {
                hienCanhBaoTrungLich();
                return;
            }

            if (sessionId != -1) {
                String existingStatus = currentSession != null ? currentSession.getStatus() : "Sắp tới";
                String existingLesson = currentSession != null ? currentSession.getLessonContent() : "";
                String existingFeedback = currentSession != null ? currentSession.getFeedback() : "";

                Session updatedSession = new Session(sessionId, subject, student, address, date, startTime, endTime, existingStatus, existingLesson, existingFeedback);
                int rows = db.updateSession(updatedSession);
                if (rows > 0) {
                    firebaseSync.syncUpdate(updatedSession, new FirebaseSyncHelperManager.SyncCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(AddEditSessionActivity.this, "Cập nhật buổi dạy thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onFailure(String errorMsg) {
                            Toast.makeText(AddEditSessionActivity.this, "Đã lưu SQLite (Chờ đồng bộ Firebase)", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
                } else {
                    Toast.makeText(this, "Cập nhật thất bại!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Session newSession = new Session(subject, student, address, date, startTime, endTime, "Sắp tới", "", "");
                long newId = db.addSession(newSession);
                if (newId != -1) {
                    newSession.setId((int) newId);
                    firebaseSync.syncAdd(newSession, new FirebaseSyncHelperManager.SyncCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(AddEditSessionActivity.this, "Thêm buổi dạy thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        }

                        @Override
                        public void onFailure(String errorMsg) {
                            Toast.makeText(AddEditSessionActivity.this, "Đã thêm SQLite (Chờ đồng bộ Firebase)", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
                } else {
                    Toast.makeText(this, "Thêm buổi dạy thất bại!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnDelete.setOnClickListener(v -> showDeleteDialog());
    }

    private void checkAddOrEditMode() {
        if (sessionId != -1) {
            tvTitle.setText("Sửa buổi dạy");
            btnSave.setText("Cập nhật bản ghi");
            btnDelete.setVisibility(View.VISIBLE);
            btnAttendance.setVisibility(View.VISIBLE);

            currentSession = db.getSessionById(sessionId);

            if (currentSession != null) {
                edtSubject.setText(currentSession.getSubject());
                edtAddress.setText(currentSession.getAddress());
                btnDate.setText(currentSession.getDate());
                btnStartTime.setText(currentSession.getStartTime());
                btnEndTime.setText(currentSession.getEndTime());

                if (currentSession.getLessonContent() != null && !currentSession.getLessonContent().isEmpty()) {
                    edtNote.setText(currentSession.getLessonContent());
                }

                if (currentSession.getStudentName() != null && studentList.contains(currentSession.getStudentName())) {
                    int index = studentList.indexOf(currentSession.getStudentName());
                    spStudent.setSelection(index);
                }
            }
        } else {
            tvTitle.setText("Thêm buổi dạy");
            btnSave.setText("Thêm bản ghi");
            btnDelete.setVisibility(View.GONE);

            btnAttendance.setVisibility(View.GONE);

            String passedDate = getIntent().getStringExtra("SELECTED_DATE");
            if (passedDate != null && !passedDate.isEmpty()) {
                btnDate.setText(passedDate);
            } else {
                btnDate.setText("07/12/2026");
            }

            btnStartTime.setText("15:00");
            btnEndTime.setText("16:30");
        }
    }
}