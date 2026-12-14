package com.example.giasumate.activity;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.R;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.ImageStorage;
import com.example.giasumate.util.SessionHelper;
import com.example.giasumate.util.ThumbnailLoader;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeworkFormActivity extends AppCompatActivity {

    public static final String EXTRA_ASSIGNMENT_KEY = "assignment_key";

    private static final String STATE_DEADLINE = "deadline";
    private static final String STATE_SELECTED = "selected";
    private static final String STATE_ATTACHMENT = "attachment";
    private static final String STATE_NEW_ATTACHMENT = "new_attachment";
    private static final String STATE_PENDING_PHOTO = "pending_photo";

    private DatabaseHelper databaseHelper;
    private SyncManager syncManager;
    private String firebaseUid;

    private TextView tvStudents;
    private EditText edtTitle;
    private EditText edtDescription;
    private EditText edtLink;
    private TextView tvDeadline;
    private ImageView imgAttachment;
    private View btnRemoveAttachment;

    private final List<Student> students = new ArrayList<>();
    private final Set<Integer> selectedStudentIds = new LinkedHashSet<>();
    private final Map<Integer, Homework> existingByStudent = new HashMap<>();

    private String assignmentKey;
    private boolean editMode;
    private String deadline;
    private String originalAttachment;
    private String attachmentPath;
    private String newAttachmentPath;
    private String pendingPhotoPath;
    private boolean saved;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_homework_form);

        databaseHelper = new DatabaseHelper(this);
        syncManager = new SyncManager(databaseHelper);
        firebaseUid = SessionHelper.getFirebaseUid(this);
        Tutor tutor = SessionHelper.getCurrentTutor(this, databaseHelper);
        if (tutor == null) {
            Toast.makeText(this, "Phiên đăng nhập không hợp lệ.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvStudents = findViewById(R.id.tvStudents);
        edtTitle = findViewById(R.id.edtTitle);
        edtDescription = findViewById(R.id.edtDescription);
        edtLink = findViewById(R.id.edtLink);
        tvDeadline = findViewById(R.id.tvDeadline);
        imgAttachment = findViewById(R.id.imgAttachment);
        btnRemoveAttachment = findViewById(R.id.btnRemoveAttachment);
        TextView tvFormTitle = findViewById(R.id.tvFormTitle);
        Button btnSave = findViewById(R.id.btnSaveHomework);

        students.addAll(databaseHelper.getStudentsByTutor(tutor.getTutor_id()));

        assignmentKey = getIntent().getStringExtra(EXTRA_ASSIGNMENT_KEY);
        editMode = assignmentKey != null;
        if (editMode) {
            List<Homework> rows = databaseHelper.getHomeworksByAssignment(tutor.getTutor_id(), assignmentKey);
            if (rows.isEmpty()) {
                Toast.makeText(this, "Không tìm thấy bài tập.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            for (Homework hw : rows) existingByStudent.put(hw.getStudentId(), hw);
            Homework first = rows.get(0);
            tvFormTitle.setText("Sửa bài tập");
            btnSave.setText("Lưu thay đổi");
            if (savedInstanceState == null) {
                edtTitle.setText(first.getTitle());
                edtDescription.setText(first.getDescription());
                edtLink.setText(first.getReferenceLink());
                deadline = first.getDeadline();
                attachmentPath = first.getAttachmentUri();
                selectedStudentIds.addAll(existingByStudent.keySet());
            }
            originalAttachment = first.getAttachmentUri();
        } else {
            assignmentKey = HomeworkRules.newAssignmentKey();
        }

        if (savedInstanceState != null) {
            deadline = savedInstanceState.getString(STATE_DEADLINE);
            attachmentPath = savedInstanceState.getString(STATE_ATTACHMENT);
            newAttachmentPath = savedInstanceState.getString(STATE_NEW_ATTACHMENT);
            pendingPhotoPath = savedInstanceState.getString(STATE_PENDING_PHOTO);
            int[] ids = savedInstanceState.getIntArray(STATE_SELECTED);
            if (ids != null) for (int id : ids) selectedStudentIds.add(id);
        }

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (pendingPhotoPath == null) return;
            File file = new File(pendingPhotoPath);
            pendingPhotoPath = null;
            if (Boolean.TRUE.equals(success) && file.length() > 0) {
                setNewAttachment(file.getAbsolutePath());
            } else {
                file.delete();
            }
        });

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri == null) return;
            executor.execute(() -> {
                try {
                    File file = ImageStorage.copyFromUri(this, uri, 0);
                    runOnUiThread(() -> setNewAttachment(file.getAbsolutePath()));
                } catch (IOException e) {
                    runOnUiThread(() -> Toast.makeText(this, "Không lưu được ảnh đã chọn.", Toast.LENGTH_SHORT).show());
                }
            });
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        tvStudents.setOnClickListener(v -> showStudentPicker());
        tvDeadline.setOnClickListener(v -> showDatePicker());
        findViewById(R.id.btnAttachCamera).setOnClickListener(v -> launchCamera());
        findViewById(R.id.btnAttachGallery).setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnRemoveAttachment.setOnClickListener(v -> {
            discardNewAttachment();
            attachmentPath = null;
            renderAttachment();
        });
        btnSave.setOnClickListener(v -> save());

        renderStudents();
        renderDeadline();
        renderAttachment();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DEADLINE, deadline);
        outState.putString(STATE_ATTACHMENT, attachmentPath);
        outState.putString(STATE_NEW_ATTACHMENT, newAttachmentPath);
        outState.putString(STATE_PENDING_PHOTO, pendingPhotoPath);
        int[] ids = new int[selectedStudentIds.size()];
        int i = 0;
        for (int id : selectedStudentIds) ids[i++] = id;
        outState.putIntArray(STATE_SELECTED, ids);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!saved && isFinishing()) discardNewAttachment();
        executor.shutdown();
    }

    private void launchCamera() {
        File file = ImageStorage.createPhotoFile(this, 0);
        pendingPhotoPath = file.getAbsolutePath();
        try {
            takePictureLauncher.launch(ImageStorage.getUriForFile(this, file));
        } catch (ActivityNotFoundException e) {
            pendingPhotoPath = null;
            Toast.makeText(this, "Không tìm thấy ứng dụng Camera trên máy.", Toast.LENGTH_SHORT).show();
        }
    }

    private void setNewAttachment(String path) {
        discardNewAttachment();
        newAttachmentPath = path;
        attachmentPath = path;
        renderAttachment();
    }

    private void discardNewAttachment() {
        if (newAttachmentPath != null) {
            ImageStorage.deleteIfOwned(this, newAttachmentPath);
            ThumbnailLoader.evict(newAttachmentPath);
            newAttachmentPath = null;
        }
    }

    private void showStudentPicker() {
        if (students.isEmpty()) {
            Toast.makeText(this, "Chưa có học sinh nào trong danh sách.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[students.size()];
        boolean[] checked = new boolean[students.size()];
        for (int i = 0; i < students.size(); i++) {
            Student s = students.get(i);
            labels[i] = s.getFullName() + " · " + s.getGradeSubject();
            checked[i] = selectedStudentIds.contains(s.getStudent_id());
        }
        new AlertDialog.Builder(this)
                .setTitle("Chọn học sinh")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xong", (dialog, which) -> {
                    selectedStudentIds.clear();
                    for (int i = 0; i < students.size(); i++) {
                        if (checked[i]) selectedStudentIds.add(students.get(i).getStudent_id());
                    }
                    renderStudents();
                })
                .show();
    }

    private void renderStudents() {
        List<String> names = new ArrayList<>();
        for (Student s : students) {
            if (selectedStudentIds.contains(s.getStudent_id())) names.add(s.getFullName());
        }
        tvStudents.setText(names.isEmpty() ? "" : String.join(", ", names));
        tvStudents.setError(null);
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        if (deadline != null && deadline.length() == 10) {
            calendar.set(Integer.parseInt(deadline.substring(0, 4)),
                    Integer.parseInt(deadline.substring(5, 7)) - 1,
                    Integer.parseInt(deadline.substring(8, 10)));
        }
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            deadline = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
            renderDeadline();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        if (!editMode) {
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);
            dialog.getDatePicker().setMinDate(today.getTimeInMillis());
        }
        dialog.show();
    }

    private void renderDeadline() {
        tvDeadline.setText(deadline == null ? "" : HomeworkRules.toDisplayDate(deadline));
        tvDeadline.setError(null);
    }

    private void renderAttachment() {
        ThumbnailLoader.load(imgAttachment, attachmentPath, 1080, R.drawable.ic_gallery);
        btnRemoveAttachment.setVisibility(attachmentPath == null ? View.GONE : View.VISIBLE);
    }

    private void save() {
        String title = edtTitle.getText().toString().trim();
        String description = edtDescription.getText().toString().trim();
        String rawLink = edtLink.getText().toString().trim();

        if (selectedStudentIds.isEmpty()) {
            tvStudents.setError("Chọn ít nhất một học sinh");
            Toast.makeText(this, "Vui lòng chọn học sinh.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!HomeworkRules.isValidTitle(title)) {
            edtTitle.setError("Vui lòng nhập tiêu đề bài tập");
            edtTitle.requestFocus();
            return;
        }
        if (!rawLink.isEmpty() && HomeworkRules.normalizeLink(rawLink) == null) {
            edtLink.setError("Link không hợp lệ");
            edtLink.requestFocus();
            return;
        }
        if (deadline == null) {
            tvDeadline.setError("Chọn hạn nộp");
            Toast.makeText(this, "Vui lòng chọn hạn nộp.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Homework> toRemove = new ArrayList<>();
        for (Map.Entry<Integer, Homework> entry : existingByStudent.entrySet()) {
            if (!selectedStudentIds.contains(entry.getKey())) toRemove.add(entry.getValue());
        }

        String link = rawLink.isEmpty() ? null : rawLink;
        if (toRemove.isEmpty()) {
            persist(title, description, link, toRemove);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Bỏ học sinh khỏi bài tập")
                .setMessage("Bài làm, điểm và nhận xét của " + toRemove.size()
                        + " học sinh bị bỏ chọn sẽ bị xóa. Tiếp tục?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tiếp tục", (d, w) -> persist(title, description, link, toRemove))
                .show();
    }

    private void persist(String title, String description, String link, List<Homework> toRemove) {
        for (Homework hw : toRemove) {
            databaseHelper.deleteHomework(hw.getHomework_id());
            ImageStorage.deleteIfOwned(this, hw.getImageUri());
            syncManager.deleteHomeworkNode(firebaseUid, hw.getHomework_id());
        }

        for (int studentId : selectedStudentIds) {
            Homework hw = existingByStudent.get(studentId);
            boolean isNew = hw == null;
            if (isNew) {
                hw = new Homework();
                hw.setStudentId(studentId);
                hw.setStatus(HomeworkRules.STATUS_PENDING);
                hw.setAssignmentKey(assignmentKey);
            }
            hw.setTitle(title);
            hw.setDescription(description.isEmpty() ? null : description);
            hw.setReferenceLink(link);
            hw.setDeadline(deadline);
            hw.setAttachmentUri(attachmentPath);
            if (hw.getAssignmentKey() == null) hw.setAssignmentKey(assignmentKey);

            if (isNew) {
                long id = databaseHelper.insertHomework(hw);
                if (id <= 0) {
                    Toast.makeText(this, "Không lưu được bài tập.", Toast.LENGTH_SHORT).show();
                    return;
                }
                hw.setHomework_id((int) id);
            } else {
                databaseHelper.updateHomework(hw);
            }
            syncManager.syncHomework(firebaseUid, hw);
        }

        if (originalAttachment != null && !originalAttachment.equals(attachmentPath)) {
            ImageStorage.deleteIfOwned(this, originalAttachment);
            ThumbnailLoader.evict(originalAttachment);
        }
        saved = true;
        Toast.makeText(this, editMode ? "Đã cập nhật bài tập" : "Đã giao bài tập", Toast.LENGTH_SHORT).show();
        finish();
    }
}
