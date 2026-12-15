package com.example.giasumate.activity;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.example.giasumate.R;
import com.example.giasumate.database.DatabaseHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class AddEditStudentActivity extends AppCompatActivity {

    public static final String EXTRA_STUDENT_ID = "student_id";

    private MaterialToolbar toolbar;
    private ImageView ivStudentAvatar;
    private MaterialButton btnPickGallery, btnTakePhoto, btnSaveStudent;
    private MaterialSwitch switchActiveStatus;

    private TextInputLayout tilStudentName, tilGradeSubject, tilParentPhone, tilTuitionPerSession;
    private TextInputEditText etStudentName, etGradeSubject, etParentName,
            etParentPhone, etParentEmail, etAddress, etTuitionPerSession, etNote;

    private DatabaseHelper dbHelper;
    private String editingStudentId = null;
    private String currentAvatarPath = null;
    private Uri pendingCameraUri = null;
    private File pendingCameraFile = null;

    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<Uri> cameraLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_student);

        dbHelper = new DatabaseHelper(this);
        initViews();
        initResultLaunchers();
        setupListeners();

        editingStudentId = getIntent().getStringExtra(EXTRA_STUDENT_ID);
        if (!TextUtils.isEmpty(editingStudentId)) {
            toolbar.setTitle("Sửa hồ sơ học sinh");
            btnSaveStudent.setText("Cập nhật hồ sơ");
            loadStudentForEdit(editingStudentId);
        } else {
            toolbar.setTitle("Thêm hồ sơ học sinh");
            btnSaveStudent.setText("Lưu hồ sơ học sinh");
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAddEditStudent);
        ivStudentAvatar = findViewById(R.id.ivStudentAvatar);
        btnPickGallery = findViewById(R.id.btnPickGallery);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        btnSaveStudent = findViewById(R.id.btnSaveStudent);
        switchActiveStatus = findViewById(R.id.switchActiveStatus);

        tilStudentName = findViewById(R.id.tilStudentName);
        tilGradeSubject = findViewById(R.id.tilGradeSubject);
        tilParentPhone = findViewById(R.id.tilParentPhone);
        tilTuitionPerSession = findViewById(R.id.tilTuitionPerSession);

        etStudentName = findViewById(R.id.etStudentName);
        etGradeSubject = findViewById(R.id.etGradeSubject);
        etParentName = findViewById(R.id.etParentName);
        etParentPhone = findViewById(R.id.etParentPhone);
        etParentEmail = findViewById(R.id.etParentEmail);
        etAddress = findViewById(R.id.etAddress);
        etTuitionPerSession = findViewById(R.id.etTuitionPerSession);
        etNote = findViewById(R.id.etNote);
    }

    private void initResultLaunchers() {
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        String savedPath = copyUriToInternalAvatar(uri);
                        if (savedPath != null) {
                            currentAvatarPath = savedPath;
                            displayAvatar(currentAvatarPath);
                        } else {
                            Toast.makeText(this, "Không thể lưu ảnh đã chọn", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (Boolean.TRUE.equals(success) && pendingCameraFile != null && pendingCameraFile.exists()) {
                        currentAvatarPath = pendingCameraFile.getAbsolutePath();
                        displayAvatar(currentAvatarPath);
                    } else if (pendingCameraFile != null && pendingCameraFile.exists()) {
                        // Dọn file tạm nếu người dùng hủy chụp
                        //noinspection ResultOfMethodCallIgnored
                        pendingCameraFile.delete();
                    }
                }
        );
    }

    private void setupListeners() {
        toolbar.setNavigationOnClickListener(v -> finish());

        switchActiveStatus.setOnCheckedChangeListener((buttonView, isChecked) ->
                switchActiveStatus.setText(isChecked ? "Trạng thái: Đang học" : "Trạng thái: Tạm nghỉ")
        );

        btnPickGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        btnTakePhoto.setOnClickListener(v -> startCameraCapture());

        btnSaveStudent.setOnClickListener(v -> validateAndSaveStudent());
    }

    private void startCameraCapture() {
        try {
            File avatarDir = getAvatarDirectory();
            pendingCameraFile = new File(avatarDir, "avatar_" + UUID.randomUUID() + ".jpg");
            String authority = getPackageName() + ".fileprovider";
            pendingCameraUri = FileProvider.getUriForFile(this, authority, pendingCameraFile);
            cameraLauncher.launch(pendingCameraUri);
        } catch (Exception e) {
            Toast.makeText(this, "Không mở được camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private File getAvatarDirectory() {
        File dir = new File(getFilesDir(), "student_avatars");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    @Nullable
    private String copyUriToInternalAvatar(Uri sourceUri) {
        File destFile = new File(getAvatarDirectory(), "avatar_" + UUID.randomUUID() + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(sourceUri);
             OutputStream out = new FileOutputStream(destFile)) {
            if (in == null) return null;
            byte[] buffer = new byte[4096];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
            return destFile.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    private void displayAvatar(@Nullable String path) {
        if (!TextUtils.isEmpty(path)) {
            File file = new File(path);
            if (file.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                if (bitmap != null) {
                    ivStudentAvatar.setImageBitmap(bitmap);
                    return;
                }
            }
        }
        ivStudentAvatar.setImageResource(R.drawable.ic_student_avatar_default);
    }

    private void loadStudentForEdit(String studentId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT * FROM Student WHERE id = ? LIMIT 1", new String[]{studentId})) {
            if (cursor != null && cursor.moveToFirst()) {
                etStudentName.setText(getStringSafe(cursor, "name", "full_name", "student_name"));
                etGradeSubject.setText(getStringSafe(cursor, "grade_subject", "subject", "grade", "class_name"));
                etParentName.setText(getStringSafe(cursor, "parent_name", "guardian_name"));
                etParentPhone.setText(getStringSafe(cursor, "parent_phone", "phone", "guardian_phone"));
                etParentEmail.setText(getStringSafe(cursor, "parent_email", "email", "guardian_email"));
                etAddress.setText(getStringSafe(cursor, "address", "study_address"));

                double tuition = getDoubleSafe(cursor, "tuition_per_session", "tuition_fee", "fee_per_session", "price");
                if (tuition > 0) {
                    etTuitionPerSession.setText(tuition % 1 == 0
                            ? String.format(Locale.US, "%.0f", tuition)
                            : String.valueOf(tuition));
                }

                etNote.setText(getStringSafe(cursor, "note", "notes"));
                currentAvatarPath = getStringSafe(cursor, "avatar_path", "avatar", "photo_path");
                displayAvatar(currentAvatarPath);

                String status = getStringSafe(cursor, "status");
                boolean isActive = TextUtils.isEmpty(status)
                        || "Đang học".equalsIgnoreCase(status)
                        || "ACTIVE".equalsIgnoreCase(status)
                        || "1".equals(status);
                switchActiveStatus.setChecked(isActive);
                switchActiveStatus.setText(isActive ? "Trạng thái: Đang học" : "Trạng thái: Tạm nghỉ");
            }
        } catch (Exception e) {
            Toast.makeText(this, "Không tải được dữ liệu học sinh", Toast.LENGTH_SHORT).show();
        }
    }

    private void validateAndSaveStudent() {
        tilStudentName.setError(null);
        tilGradeSubject.setError(null);
        tilParentPhone.setError(null);
        tilTuitionPerSession.setError(null);

        String name = textOf(etStudentName);
        String gradeSubject = textOf(etGradeSubject);
        String parentName = textOf(etParentName);
        String parentPhone = textOf(etParentPhone);
        String parentEmail = textOf(etParentEmail);
        String address = textOf(etAddress);
        String tuitionRaw = textOf(etTuitionPerSession);
        String note = textOf(etNote);
        String status = switchActiveStatus.isChecked() ? "Đang học" : "Tạm nghỉ";

        boolean hasError = false;

        if (TextUtils.isEmpty(name)) {
            tilStudentName.setError("Vui lòng nhập họ tên học sinh");
            hasError = true;
        }
        if (TextUtils.isEmpty(gradeSubject)) {
            tilGradeSubject.setError("Vui lòng nhập khối lớp / môn học");
            hasError = true;
        }
        if (TextUtils.isEmpty(parentPhone)) {
            tilParentPhone.setError("Vui lòng nhập SĐT phụ huynh");
            hasError = true;
        }

        double tuitionPerSession = 0;
        if (!TextUtils.isEmpty(tuitionRaw)) {
            try {
                tuitionPerSession = Double.parseDouble(tuitionRaw);
                if (tuitionPerSession < 0) {
                    tilTuitionPerSession.setError("Học phí phải lớn hơn hoặc bằng 0");
                    hasError = true;
                }
            } catch (NumberFormatException e) {
                tilTuitionPerSession.setError("Mức học phí không hợp lệ");
                hasError = true;
            }
        }

        if (hasError) {
            return;
        }

        String studentId = !TextUtils.isEmpty(editingStudentId)
                ? editingStudentId
                : "stu_" + UUID.randomUUID().toString().substring(0, 8);
        long now = System.currentTimeMillis();

        boolean savedLocal = saveToSqlite(
                studentId, name, gradeSubject, parentName, parentPhone,
                parentEmail, address, tuitionPerSession, note, status,
                currentAvatarPath, now
        );

        if (!savedLocal) {
            Toast.makeText(this, "Lưu hồ sơ vào SQLite thất bại", Toast.LENGTH_SHORT).show();
            return;
        }

        syncToFirebase(
                studentId, name, gradeSubject, parentName, parentPhone,
                parentEmail, address, tuitionPerSession, note, status,
                currentAvatarPath, now
        );

        Toast.makeText(this, "Đã lưu hồ sơ học sinh thành công", Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private boolean saveToSqlite(
            String id, String name, String gradeSubject, String parentName,
            String parentPhone, String parentEmail, String address,
            double tuitionPerSession, String note, String status,
            @Nullable String avatarPath, long updatedAt
    ) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("name", name);
        values.put("grade_subject", gradeSubject);
        values.put("parent_name", parentName);
        values.put("parent_phone", parentPhone);
        values.put("parent_email", parentEmail);
        values.put("address", address);
        values.put("tuition_per_session", tuitionPerSession);
        values.put("note", note);
        values.put("status", status);
        values.put("avatar_path", avatarPath);
        values.put("updated_at", updatedAt);
        values.put("is_synced", 0);

        if (TextUtils.isEmpty(editingStudentId)) {
            values.put("created_at", updatedAt);
            long rowId = db.insertWithOnConflict("Student", null, values, SQLiteDatabase.CONFLICT_REPLACE);
            return rowId != -1;
        } else {
            int rows = db.update("Student", values, "id = ?", new String[]{id});
            if (rows <= 0) {
                long rowId = db.insertWithOnConflict("Student", null, values, SQLiteDatabase.CONFLICT_REPLACE);
                return rowId != -1;
            }
            return true;
        }
    }

    private void syncToFirebase(
            String id, String name, String gradeSubject, String parentName,
            String parentPhone, String parentEmail, String address,
            double tuitionPerSession, String note, String status,
            @Nullable String avatarPath, long updatedAt
    ) {
        try {
            DatabaseReference ref = FirebaseDatabase.getInstance()
                    .getReference("students")
                    .child(id);

            Map<String, Object> data = new HashMap<>();
            data.put("id", id);
            data.put("name", name);
            data.put("grade_subject", gradeSubject);
            data.put("parent_name", parentName);
            data.put("parent_phone", parentPhone);
            data.put("parent_email", parentEmail);
            data.put("address", address);
            data.put("tuition_per_session", tuitionPerSession);
            data.put("note", note);
            data.put("status", status);
            data.put("avatar_path", avatarPath != null ? avatarPath : "");
            data.put("updated_at", updatedAt);

            ref.setValue(data).addOnSuccessListener(unused -> {
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                ContentValues cv = new ContentValues();
                cv.put("is_synced", 1);
                db.update("Student", cv, "id = ?", new String[]{id});
            });
        } catch (Exception ignored) {
            // Giữ dữ liệu local nếu chưa có kết nối mạng hoặc Firebase chưa cấu hình xong
        }
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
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