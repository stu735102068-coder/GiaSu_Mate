package com.example.giasumate.activity;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.R;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Student;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentDetailActivity extends AppCompatActivity {

    public static final String EXTRA_STUDENT_ID = "student_id";

    private MaterialToolbar toolbar;
    private ImageView ivDetailAvatar;
    private TextView tvDetailName, tvDetailGradeSubject, tvDetailStatusBadge,
            tvDetailParentInfo, tvDetailTuition, tvDetailAddress, tvDetailNote, tvStudyHistory;
    private MaterialButton btnCallParent, btnSmsParent, btnOpenMap,
            btnEditStudent, btnTogglePauseStatus, btnDeleteStudent;

    private DatabaseHelper dbHelper;
    private int studentId = -1;
    private String currentStatus = "Đang học";
    private String parentPhone = "";
    private String studyAddress = "";

    private final ActivityResultLauncher<Intent> editStudentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadStudentDetails();
                    loadStudyAndTuitionHistory();
                }
            }
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_detail);

        dbHelper = new DatabaseHelper(this);

        int studentIdExtra = getIntent().getIntExtra(EXTRA_STUDENT_ID, -1);
        if (studentIdExtra <= 0) {
            String strId = getIntent().getStringExtra(EXTRA_STUDENT_ID);
            if (!TextUtils.isEmpty(strId)) {
                try {
                    studentIdExtra = Integer.parseInt(strId);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (studentIdExtra <= 0) {
            Toast.makeText(this, "Không tìm thấy mã học sinh", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        studentId = studentIdExtra;

        initViews();
        setupListeners();
        loadStudentDetails();
        loadStudyAndTuitionHistory();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarStudentDetail);
        ivDetailAvatar = findViewById(R.id.ivDetailAvatar);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailGradeSubject = findViewById(R.id.tvDetailGradeSubject);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailParentInfo = findViewById(R.id.tvDetailParentInfo);
        tvDetailTuition = findViewById(R.id.tvDetailTuition);
        tvDetailAddress = findViewById(R.id.tvDetailAddress);
        tvDetailNote = findViewById(R.id.tvDetailNote);
        tvStudyHistory = findViewById(R.id.tvStudyHistory);

        btnCallParent = findViewById(R.id.btnCallParent);
        btnSmsParent = findViewById(R.id.btnSmsParent);
        btnOpenMap = findViewById(R.id.btnOpenMap);
        btnEditStudent = findViewById(R.id.btnEditStudent);
        btnTogglePauseStatus = findViewById(R.id.btnTogglePauseStatus);
        btnDeleteStudent = findViewById(R.id.btnDeleteStudent);
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> finish());

        btnCallParent.setOnClickListener(v -> openDialer());
        btnSmsParent.setOnClickListener(v -> openSms());
        btnOpenMap.setOnClickListener(v -> openGoogleMaps());

        btnEditStudent.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddEditStudentActivity.class);
            intent.putExtra(AddEditStudentActivity.EXTRA_STUDENT_ID, studentId);
            editStudentLauncher.launch(intent);
        });

        btnTogglePauseStatus.setOnClickListener(v -> togglePauseStatus());
        btnDeleteStudent.setOnClickListener(v -> confirmDeleteStudent());
    }

    private void loadStudentDetails() {
        Student student = dbHelper.getStudentById(studentId);
        if (student != null) {
            String name = student.getFullName();
            String gradeSubject = student.getGradeSubject();
            String parentName = student.getParentName();
            parentPhone = student.getParentPhone();
            String parentEmail = student.getParentEmail();
            studyAddress = student.getAddress();
            String note = student.getNote();
            String avatarPath = student.getAvatarUri();
            double tuition = student.getFeePerSession();

            boolean isPaused = "Tạm nghỉ".equalsIgnoreCase(student.getStatus());
            currentStatus = isPaused ? "Tạm nghỉ" : "Đang học";

            tvDetailName.setText(!TextUtils.isEmpty(name) ? name : "Chưa có tên");
            tvDetailGradeSubject.setText(!TextUtils.isEmpty(gradeSubject) ? gradeSubject : "Chưa cập nhật lớp/môn");

            NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
            String formattedTuition = nf.format(tuition) + " VNĐ / buổi";

            tvDetailParentInfo.setText("Phụ huynh: "
                    + (!TextUtils.isEmpty(parentName) ? parentName : "—")
                    + " | SĐT: " + (!TextUtils.isEmpty(parentPhone) ? parentPhone : "—")
                    + (!TextUtils.isEmpty(parentEmail) ? "\nEmail: " + parentEmail : ""));
            tvDetailTuition.setText("Mức học phí: " + formattedTuition);
            tvDetailAddress.setText("Địa chỉ học: " + (!TextUtils.isEmpty(studyAddress) ? studyAddress : "Chưa cập nhật"));
            tvDetailNote.setText("Ghi chú: " + (!TextUtils.isEmpty(note) ? note : "Không có ghi chú"));

            updateStatusUi(isPaused);
            displayAvatar(avatarPath);
        } else {
            Toast.makeText(this, "Hồ sơ học sinh không còn tồn tại", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void updateStatusUi(boolean isPaused) {
        if (isPaused) {
            tvDetailStatusBadge.setText("Tạm nghỉ");
            tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_status_paused);
            tvDetailStatusBadge.setTextColor(0xFFD97706);
            btnTogglePauseStatus.setText("Bật lại trạng thái Đang học");
        } else {
            tvDetailStatusBadge.setText("Đang học");
            tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_status_active);
            tvDetailStatusBadge.setTextColor(0xFF1E88E5);
            btnTogglePauseStatus.setText("Chuyển sang Tạm nghỉ");
        }
    }

    private void displayAvatar(@Nullable String path) {
        if (!TextUtils.isEmpty(path)) {
            File file = new File(path);
            if (file.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bitmap != null) {
                    ivDetailAvatar.setImageBitmap(bitmap);
                    return;
                }
            }
        }
        ivDetailAvatar.setImageResource(R.drawable.ic_student_avatar_default);
    }

    private void loadStudyAndTuitionHistory() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<String> lines = new ArrayList<>();

        // Đọc lịch sử buổi học (nếu bảng Session tồn tại)
        try (Cursor cSession = db.rawQuery("SELECT * FROM Session WHERE student_id = ? LIMIT 10", new String[]{String.valueOf(studentId)})) {
            while (cSession != null && cSession.moveToNext()) {
                String dateStr = getStringSafe(cSession, "session_date", "date", "start_time", "created_at");
                String topic = getStringSafe(cSession, "topic", "title", "note", "status");
                lines.add("• Buổi học"
                        + (!TextUtils.isEmpty(dateStr) ? " (" + dateStr + ")" : "")
                        + (!TextUtils.isEmpty(topic) ? ": " + topic : ""));
            }
        } catch (Exception ignored) {
            // Bỏ qua nếu cột hoặc bảng chưa có bản ghi
        }

        // Đọc lịch sử học phí (giữ nguyên khi chuyển 'Tạm nghỉ')
        try (Cursor cTuition = db.rawQuery("SELECT * FROM Tuition WHERE student_id = ? LIMIT 10", new String[]{String.valueOf(studentId)})) {
            while (cTuition != null && cTuition.moveToNext()) {
                double amount = getDoubleSafe(cTuition, "amount", "total_amount", "fee", "tuition_amount");
                String status = getStringSafe(cTuition, "status", "payment_status", "paid_at", "created_at");
                lines.add("• Học phí: "
                        + NumberFormat.getInstance(new Locale("vi", "VN")).format(amount) + " VNĐ"
                        + (!TextUtils.isEmpty(status) ? " (" + status + ")" : ""));
            }
        } catch (Exception ignored) {
            // Bỏ qua nếu cột hoặc bảng chưa có bản ghi
        }

        if (lines.isEmpty()) {
            tvStudyHistory.setText("Chưa có lịch sử buổi học hoặc học phí nào cho học sinh này.");
        } else {
            tvStudyHistory.setText(TextUtils.join("\n", lines));
        }
    }

    private void openDialer() {
        if (TextUtils.isEmpty(parentPhone.trim())) {
            Toast.makeText(this, "Học sinh chưa có số điện thoại phụ huynh", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + Uri.encode(parentPhone.trim())));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Thiết bị không hỗ trợ ứng dụng gọi điện", Toast.LENGTH_SHORT).show();
        }
    }

    private void openSms() {
        if (TextUtils.isEmpty(parentPhone.trim())) {
            Toast.makeText(this, "Học sinh chưa có số điện thoại phụ huynh", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("smsto:" + Uri.encode(parentPhone.trim())));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Thiết bị không hỗ trợ ứng dụng nhắn tin SMS", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGoogleMaps() {
        if (TextUtils.isEmpty(studyAddress.trim())) {
            Toast.makeText(this, "Chưa có địa chỉ học để mở bản đồ", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri gmmIntentUri = Uri.parse("geo:0,0?q=" + Uri.encode(studyAddress.trim()));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            try {
                startActivity(fallbackIntent);
            } catch (ActivityNotFoundException ex) {
                Toast.makeText(this, "Không tìm thấy ứng dụng Google Maps hoặc bản đồ", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void togglePauseStatus() {
        Student student = dbHelper.getStudentById(studentId);
        if (student == null) {
            Toast.makeText(this, "Không tìm thấy thông tin học sinh", Toast.LENGTH_SHORT).show();
            return;
        }

        String nextStatus = "Đang học".equalsIgnoreCase(currentStatus) ? "Tạm nghỉ" : "Đang học";
        student.setStatus(nextStatus);

        int rows = dbHelper.updateStudent(student);
        if (rows > 0) {
            currentStatus = nextStatus;
            updateStatusUi("Tạm nghỉ".equals(currentStatus));
            FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
            if (currentUser != null) {
                new SyncManager(dbHelper).syncStudent(currentUser.getUid(), student);
            }
            setResult(RESULT_OK);
            Toast.makeText(this, "Đã chuyển trạng thái sang \"" + nextStatus + "\"", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Không cập nhật được trạng thái", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDeleteStudent() {
        new AlertDialog.Builder(this)
                .setTitle("Xác nhận xóa hồ sơ")
                .setMessage("Bạn có chắc chắn muốn xóa hồ sơ học sinh này khỏi SQLite và Firebase không?")
                .setPositiveButton("Xóa", (dialog, which) -> deleteStudentSynced())
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void deleteStudentSynced() {
        int deletedRows = dbHelper.deleteStudent(studentId);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            new SyncManager(dbHelper).deleteStudentNode(currentUser.getUid(), studentId);
        }

        if (deletedRows > 0) {
            setResult(RESULT_OK);
            Toast.makeText(this, "Đã xóa hồ sơ học sinh", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Không xóa được hồ sơ trong SQLite", Toast.LENGTH_SHORT).show();
        }
    }

    private String getStringSafe(Cursor cursor, String... columnNames) {
        for (String col : columnNames) {
            int idx = cursor.getColumnIndex(col);
            if (idx != -1 && !cursor.isNull(idx)) {
                return cursor.getString(idx);
            }
        }
        return "";
    }

    private double getDoubleSafe(Cursor cursor, String... columnNames) {
        for (String col : columnNames) {
            int idx = cursor.getColumnIndex(col);
            if (idx != -1 && !cursor.isNull(idx)) {
                return cursor.getDouble(idx);
            }
        }
        return 0;
    }
}
