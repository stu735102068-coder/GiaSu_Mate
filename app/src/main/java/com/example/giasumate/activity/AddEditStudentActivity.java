package com.example.giasumate.activity;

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
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.SessionHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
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
    private int editingStudentId = -1;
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

        int studentIdExtra = getIntent().getIntExtra(EXTRA_STUDENT_ID, -1);
        if (studentIdExtra <= 0) {
            String strId = getIntent().getStringExtra(EXTRA_STUDENT_ID);
            if (!TextUtils.isEmpty(strId)) {
                try {
                    studentIdExtra = Integer.parseInt(strId);
                } catch (NumberFormatException ignored) {}
            }
        }

        if (studentIdExtra > 0) {
            editingStudentId = studentIdExtra;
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

    private void loadStudentForEdit(int studentId) {
        Student student = dbHelper.getStudentById(studentId);
        if (student != null) {
            etStudentName.setText(student.getFullName());
            etGradeSubject.setText(student.getGradeSubject());
            etParentName.setText(student.getParentName());
            etParentPhone.setText(student.getParentPhone());
            etParentEmail.setText(student.getParentEmail());
            etAddress.setText(student.getAddress());

            if (student.getFeePerSession() > 0) {
                etTuitionPerSession.setText(student.getFeePerSession() % 1 == 0
                        ? String.format(Locale.US, "%.0f", student.getFeePerSession())
                        : String.valueOf(student.getFeePerSession()));
            }

            etNote.setText(student.getNote());
            currentAvatarPath = student.getAvatarUri();
            displayAvatar(currentAvatarPath);

            String status = student.getStatus();
            boolean isActive = !"Tạm nghỉ".equalsIgnoreCase(status);
            switchActiveStatus.setChecked(isActive);
            switchActiveStatus.setText(isActive ? "Trạng thái: Đang học" : "Trạng thái: Tạm nghỉ");
        } else {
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

        Tutor tutor = SessionHelper.getCurrentTutor(this, dbHelper);
        if (tutor == null) {
            Toast.makeText(this, "Không tìm thấy thông tin gia sư đăng nhập", Toast.LENGTH_SHORT).show();
            return;
        }

        Student student = new Student();
        if (editingStudentId > 0) {
            student.setStudent_id(editingStudentId);
        }
        student.setTutor_id(tutor.getTutor_id());
        student.setFullName(name);
        student.setGradeSubject(gradeSubject);
        student.setParentName(parentName);
        student.setParentPhone(parentPhone);
        student.setParentEmail(parentEmail);
        student.setAddress(address);
        student.setFeePerSession(tuitionPerSession);
        student.setAvatarUri(currentAvatarPath);
        student.setStatus(status);
        student.setNote(note);

        long result;
        if (editingStudentId > 0) {
            result = dbHelper.updateStudent(student);
        } else {
            result = dbHelper.insertStudent(student);
            if (result > 0) {
                student.setStudent_id((int) result);
            }
        }

        if (result <= 0) {
            Toast.makeText(this, "Lưu hồ sơ vào SQLite thất bại", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            new SyncManager(dbHelper).syncStudent(currentUser.getUid(), student);
        }

        Toast.makeText(this, "Đã lưu hồ sơ học sinh thành công", Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
