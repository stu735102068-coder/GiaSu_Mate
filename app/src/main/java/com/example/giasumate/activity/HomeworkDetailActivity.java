package com.example.giasumate.activity;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.giasumate.R;
import com.example.giasumate.adapter.HomeworkAdapter;
import com.example.giasumate.cloud.SyncManager;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.ImageStorage;
import com.example.giasumate.util.ImageViewerDialog;
import com.example.giasumate.util.SessionHelper;
import com.example.giasumate.util.ThumbnailLoader;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeworkDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ASSIGNMENT_KEY = "assignment_key";
    public static final String EXTRA_FOCUS_HOMEWORK_ID = "focus_homework_id";

    private static final String STATE_ACTIVE_ID = "active_id";
    private static final String STATE_PENDING_PHOTO = "pending_photo";

    private DatabaseHelper databaseHelper;
    private SyncManager syncManager;
    private String firebaseUid;
    private int tutorId;
    private String assignmentKey;

    private TextView tvTitle, tvSubject, tvDeadline, tvDescription, tvAttachmentCount, tvStudentCount, tvOpenLink;
    private ImageView imgAttachment;
    private LinearLayout layoutStudentStatus;

    private final List<Homework> homeworks = new ArrayList<>();
    private Homework header;

    private BottomSheetDialog gradeSheet;
    private int activeHomeworkId = -1;
    private String pendingPhotoPath;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_homework_detail);

        databaseHelper = new DatabaseHelper(this);
        syncManager = new SyncManager(databaseHelper);
        firebaseUid = SessionHelper.getFirebaseUid(this);
        Tutor tutor = SessionHelper.getCurrentTutor(this, databaseHelper);
        assignmentKey = getIntent().getStringExtra(EXTRA_ASSIGNMENT_KEY);
        if (tutor == null || assignmentKey == null) {
            Toast.makeText(this, "Không mở được bài tập.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        tutorId = tutor.getTutor_id();

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvSubject = findViewById(R.id.tvDetailSubject);
        tvDeadline = findViewById(R.id.tvDetailDeadline);
        tvDescription = findViewById(R.id.tvDetailDescription);
        tvAttachmentCount = findViewById(R.id.tvAttachmentCount);
        tvStudentCount = findViewById(R.id.tvStudentCount);
        tvOpenLink = findViewById(R.id.tvOpenLink);
        imgAttachment = findViewById(R.id.imgDetailAttachment);
        layoutStudentStatus = findViewById(R.id.layoutStudentStatus);

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (pendingPhotoPath == null) return;
            File file = new File(pendingPhotoPath);
            pendingPhotoPath = null;
            if (Boolean.TRUE.equals(success) && file.length() > 0) {
                onWorkImageSaved(file.getAbsolutePath());
            } else {
                file.delete();
            }
        });

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri == null || activeHomeworkId <= 0) return;
            int homeworkId = activeHomeworkId;
            executor.execute(() -> {
                try {
                    File file = ImageStorage.copyFromUri(this, uri, homeworkId);
                    runOnUiThread(() -> onWorkImageSaved(file.getAbsolutePath()));
                } catch (IOException e) {
                    runOnUiThread(() -> Toast.makeText(this, "Không lưu được ảnh đã chọn.", Toast.LENGTH_SHORT).show());
                }
            });
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnEdit).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeworkFormActivity.class);
            intent.putExtra(HomeworkFormActivity.EXTRA_ASSIGNMENT_KEY, assignmentKey);
            startActivity(intent);
        });
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDeleteAssignment());
        findViewById(R.id.btnOpenLink).setOnClickListener(v -> openReferenceLink());
        imgAttachment.setOnClickListener(v -> {
            if (header != null && header.getAttachmentUri() != null) {
                ImageViewerDialog.show(this, header.getAttachmentUri());
            }
        });

        if (savedInstanceState != null) {
            activeHomeworkId = savedInstanceState.getInt(STATE_ACTIVE_ID, -1);
            pendingPhotoPath = savedInstanceState.getString(STATE_PENDING_PHOTO);
        } else {
            activeHomeworkId = getIntent().getIntExtra(EXTRA_FOCUS_HOMEWORK_ID, -1);
        }
        loadData();
        if (activeHomeworkId > 0 && findHomework(activeHomeworkId) != null) {
            showGradeSheet(activeHomeworkId);
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        loadData();
        if (homeworks.isEmpty()) finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ACTIVE_ID, gradeSheet != null && gradeSheet.isShowing() ? activeHomeworkId : -1);
        outState.putString(STATE_PENDING_PHOTO, pendingPhotoPath);
    }

    @Override
    protected void onDestroy() {
        if (gradeSheet != null) gradeSheet.dismiss();
        executor.shutdown();
        super.onDestroy();
    }

    private void loadData() {
        homeworks.clear();
        homeworks.addAll(databaseHelper.getHomeworksByAssignment(tutorId, assignmentKey));
        if (homeworks.isEmpty()) {
            header = null;
            return;
        }
        header = homeworks.get(0);
        renderHeader();
        renderStudents();
    }

    private Homework findHomework(int homeworkId) {
        for (Homework hw : homeworks) {
            if (hw.getHomework_id() == homeworkId) return hw;
        }
        return null;
    }

    private void renderHeader() {
        tvTitle.setText(header.getTitle());
        Student firstStudent = databaseHelper.getStudentById(header.getStudentId());
        if (firstStudent != null && firstStudent.getGradeSubject() != null) {
            tvSubject.setVisibility(View.VISIBLE);
            tvSubject.setText(firstStudent.getGradeSubject());
        } else {
            tvSubject.setVisibility(View.GONE);
        }
        tvDeadline.setText("Hạn nộp: " + HomeworkRules.toDisplayDate(header.getDeadline()));

        String description = header.getDescription();
        tvDescription.setVisibility(description == null || description.isEmpty() ? View.GONE : View.VISIBLE);
        tvDescription.setText(description);

        String attachment = header.getAttachmentUri();
        ThumbnailLoader.load(imgAttachment, attachment, 1080, R.drawable.ic_book);
        tvAttachmentCount.setText(attachment == null ? "0 ảnh" : "1 ảnh");

        boolean hasLink = HomeworkRules.normalizeLink(header.getReferenceLink()) != null;
        tvOpenLink.setText(hasLink ? "Mở tài liệu tham khảo" : "Chưa có link tài liệu");
        tvOpenLink.setAlpha(hasLink ? 1f : 0.5f);
    }

    private void renderStudents() {
        layoutStudentStatus.removeAllViews();
        tvStudentCount.setText(homeworks.size() + " học sinh");
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        LayoutInflater inflater = LayoutInflater.from(this);
        for (Homework hw : homeworks) {
            View row = inflater.inflate(R.layout.item_homework_student, layoutStudentStatus, false);
            TextView tvName = row.findViewById(R.id.tvRowStudent);
            TextView tvStatus = row.findViewById(R.id.tvRowStatus);
            TextView btnGrade = row.findViewById(R.id.btnRowGrade);

            Student student = databaseHelper.getStudentById(hw.getStudentId());
            tvName.setText(student != null ? student.getFullName() : "Học sinh không xác định");
            boolean overdue = HomeworkRules.isOverdue(hw.getStatus(), hw.getDeadline(), today);
            HomeworkAdapter.applyStatusBadge(tvStatus, hw.getStatus(), overdue, detailBadgeLabel(hw));

            btnGrade.setVisibility(HomeworkRules.STATUS_SUBMITTED.equals(hw.getStatus()) ? View.VISIBLE : View.GONE);
            btnGrade.setOnClickListener(v -> showGradeSheet(hw.getHomework_id()));
            row.setOnClickListener(v -> showGradeSheet(hw.getHomework_id()));
            layoutStudentStatus.addView(row);
        }
    }

    private String detailBadgeLabel(Homework hw) {
        if (HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
            return "Đã chấm: " + HomeworkRules.formatScoreDetail(hw.getScore()) + "đ";
        }
        return hw.getStatus();
    }

    private void showGradeSheet(int homeworkId) {
        Homework hw = findHomework(homeworkId);
        if (hw == null) return;
        activeHomeworkId = homeworkId;

        if (gradeSheet == null) {
            gradeSheet = new BottomSheetDialog(this);
            gradeSheet.setContentView(getLayoutInflater().inflate(R.layout.sheet_homework_grade,
                    (ViewGroup) null, false));
            gradeSheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            gradeSheet.getBehavior().setSkipCollapsed(true);
            gradeSheet.setOnDismissListener(d -> activeHomeworkId = -1);
        }
        bindGradeSheet(hw, true);
        if (!gradeSheet.isShowing()) gradeSheet.show();
    }

    private void bindGradeSheet(Homework hw, boolean fillInputs) {
        BottomSheetDialog sheet = gradeSheet;
        TextView tvStudent = sheet.findViewById(R.id.tvSheetStudent);
        TextView tvStatus = sheet.findViewById(R.id.tvSheetStatus);
        TextView tvSubmitted = sheet.findViewById(R.id.tvSheetSubmitted);
        ImageView imgWork = sheet.findViewById(R.id.imgSheetWork);
        TextView tvZoomHint = sheet.findViewById(R.id.tvSheetZoomHint);
        EditText edtScore = sheet.findViewById(R.id.edtSheetScore);
        EditText edtFeedback = sheet.findViewById(R.id.edtSheetFeedback);
        TextView tvHint = sheet.findViewById(R.id.tvSheetHint);
        View btnSave = sheet.findViewById(R.id.btnSheetSave);
        if (tvStudent == null || tvStatus == null || tvSubmitted == null || imgWork == null || tvZoomHint == null
                || edtScore == null || edtFeedback == null || tvHint == null || btnSave == null) {
            return;
        }

        Student student = databaseHelper.getStudentById(hw.getStudentId());
        tvStudent.setText(student != null ? student.getFullName() : "Học sinh");
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        HomeworkAdapter.applyStatusBadge(tvStatus, hw.getStatus(),
                HomeworkRules.isOverdue(hw.getStatus(), hw.getDeadline(), today), detailBadgeLabel(hw));

        if (hw.getSubmittedAt() != null) {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DAY_OF_MONTH, -1);
            String yesterday = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.getTime());
            tvSubmitted.setText(HomeworkRules.submittedLabel(hw.getSubmittedAt(), today, yesterday));
        } else {
            tvSubmitted.setText("Chưa có bài làm · Hạn nộp " + HomeworkRules.toDisplayDate(hw.getDeadline()));
        }

        String imagePath = hw.getImageUri();
        ThumbnailLoader.load(imgWork, imagePath, 1080, R.drawable.ic_gallery);
        tvZoomHint.setVisibility(imagePath == null ? View.GONE : View.VISIBLE);
        imgWork.setOnClickListener(v -> {
            if (imagePath != null) ImageViewerDialog.show(this, imagePath);
        });

        View btnCamera = sheet.findViewById(R.id.btnSheetCamera);
        View btnGallery = sheet.findViewById(R.id.btnSheetGallery);
        if (btnCamera != null) btnCamera.setOnClickListener(v -> confirmReplaceThen(hw, this::launchCamera));
        if (btnGallery != null) btnGallery.setOnClickListener(v -> confirmReplaceThen(hw, () -> pickImageLauncher.launch("image/*")));

        if (fillInputs) {
            boolean graded = HomeworkRules.STATUS_GRADED.equals(hw.getStatus());
            edtScore.setText(graded ? HomeworkRules.formatScore(hw.getScore()) : "");
            edtFeedback.setText(hw.getFeedback());
            edtScore.setError(null);
        }

        boolean canGrade = HomeworkRules.canGrade(hw.getStatus());
        tvHint.setVisibility(canGrade ? View.GONE : View.VISIBLE);
        edtScore.setEnabled(canGrade);
        edtFeedback.setEnabled(canGrade);
        btnSave.setEnabled(canGrade);
        btnSave.setAlpha(canGrade ? 1f : 0.5f);
        btnSave.setOnClickListener(v -> saveGrade(hw.getHomework_id(), edtScore, edtFeedback));
    }

    private void confirmReplaceThen(Homework hw, Runnable action) {
        if (!HomeworkRules.STATUS_GRADED.equals(hw.getStatus())) {
            action.run();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Thay ảnh bài làm")
                .setMessage("Bài này đã được chấm. Thay ảnh mới sẽ chuyển bài về trạng thái Chờ chấm để chấm lại.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Tiếp tục", (d, w) -> action.run())
                .show();
    }

    private void launchCamera() {
        if (activeHomeworkId <= 0) return;
        File file = ImageStorage.createPhotoFile(this, activeHomeworkId);
        pendingPhotoPath = file.getAbsolutePath();
        try {
            takePictureLauncher.launch(ImageStorage.getUriForFile(this, file));
        } catch (ActivityNotFoundException e) {
            pendingPhotoPath = null;
            Toast.makeText(this, "Không tìm thấy ứng dụng Camera trên máy.", Toast.LENGTH_SHORT).show();
        }
    }

    private void onWorkImageSaved(String path) {
        Homework hw = findHomework(activeHomeworkId);
        if (hw == null) {
            Homework fresh = activeHomeworkId > 0 ? databaseHelper.getHomeworkById(activeHomeworkId) : null;
            if (fresh == null) {
                ImageStorage.deleteIfOwned(this, path);
                return;
            }
            hw = fresh;
        }
        String oldPath = hw.getImageUri();
        Homework updated = new Homework(hw);
        updated.setImageUri(path);
        updated.setStatus(HomeworkRules.statusAfterImageAdded(hw.getStatus()));
        updated.setSubmittedAt(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date()));

        if (databaseHelper.updateHomework(updated) <= 0) {
            ImageStorage.deleteIfOwned(this, path);
            Toast.makeText(this, "Không lưu được ảnh bài làm.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (oldPath != null && !oldPath.equals(path)) {
            ImageStorage.deleteIfOwned(this, oldPath);
            ThumbnailLoader.evict(oldPath);
        }
        syncManager.syncHomework(firebaseUid, updated);
        Toast.makeText(this, "Đã lưu ảnh bài làm. Trạng thái: " + updated.getStatus(), Toast.LENGTH_SHORT).show();

        int id = updated.getHomework_id();
        loadData();
        Homework refreshed = findHomework(id);
        if (refreshed != null) {
            activeHomeworkId = id;
            if (gradeSheet == null || !gradeSheet.isShowing()) {
                showGradeSheet(id);
            } else {
                bindGradeSheet(refreshed, true);
            }
        }
    }

    private void saveGrade(int homeworkId, EditText edtScore, EditText edtFeedback) {
        Homework hw = findHomework(homeworkId);
        if (hw == null) return;
        if (!HomeworkRules.canGrade(hw.getStatus())) {
            Toast.makeText(this, "Bài tập chưa có bài làm để chấm.", Toast.LENGTH_SHORT).show();
            return;
        }
        Double score = HomeworkRules.parseScore(edtScore.getText().toString());
        if (score == null) {
            edtScore.setError("Điểm phải là số trong khoảng 0 – 10 (tối đa 2 chữ số thập phân)");
            edtScore.requestFocus();
            return;
        }
        String feedback = edtFeedback.getText().toString().trim();

        Homework updated = new Homework(hw);
        updated.setScore(score);
        updated.setFeedback(feedback.isEmpty() ? null : feedback);
        updated.setStatus(HomeworkRules.statusAfterGrading(hw.getStatus()));

        if (databaseHelper.updateHomework(updated) <= 0) {
            Toast.makeText(this, "Không lưu được điểm.", Toast.LENGTH_SHORT).show();
            return;
        }
        syncManager.syncHomework(firebaseUid, updated);
        Toast.makeText(this, "Đã lưu điểm " + HomeworkRules.formatScore(score) + "/10", Toast.LENGTH_SHORT).show();
        if (gradeSheet != null) gradeSheet.dismiss();
        loadData();
    }

    private void openReferenceLink() {
        String link = header == null ? null : HomeworkRules.normalizeLink(header.getReferenceLink());
        if (link == null) {
            Toast.makeText(this, "Bài tập chưa có link tài liệu tham khảo.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Không tìm thấy trình duyệt để mở tài liệu.", Toast.LENGTH_LONG).show();
        }
    }

    private void confirmDeleteAssignment() {
        if (header == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Xóa bài tập")
                .setMessage("Xóa bài \"" + header.getTitle() + "\" của " + homeworks.size()
                        + " học sinh? Ảnh bài làm, điểm và nhận xét sẽ bị xóa vĩnh viễn.")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xóa", (d, w) -> {
                    String attachment = header.getAttachmentUri();
                    for (Homework hw : homeworks) {
                        databaseHelper.deleteHomework(hw.getHomework_id());
                        ImageStorage.deleteIfOwned(this, hw.getImageUri());
                        syncManager.deleteHomeworkNode(firebaseUid, hw.getHomework_id());
                    }
                    ImageStorage.deleteIfOwned(this, attachment);
                    Toast.makeText(this, "Đã xóa bài tập", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }
}
