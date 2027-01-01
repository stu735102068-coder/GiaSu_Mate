package com.example.giasumate.activity;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.adapter.TuitionSessionAdapter;
import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;
import com.example.giasumate.util.SessionHelper;
import com.example.giasumate.util.TuitionReceiptGenerator;
import com.google.android.material.button.MaterialButton;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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
    private MaterialButton btnDetailConfirmPaid, btnDetailSendEmail, btnPreviewReceipt;

    // Các View cho mục QR Thanh toán gia sư
    private LinearLayout layoutEmptyQr, layoutQrContainer;
    private ImageView ivQrCode;
    private TextView tvBankInfoText;
    private MaterialButton btnAddQr, btnChangeQr, btnShareQr;

    private int tutorId = -1;
    private int studentId = -1;
    private String monthYear = "12/2026";

    private Student currentStudent;
    private Tuition currentTuition;
    private List<Session> taughtSessions;

    private ActivityResultLauncher<String> qrGalleryLauncher;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tuition_detail);

        dbHelper = new DatabaseHelper(this);

        tutorId = getIntent().getIntExtra(TuitionActivity.EXTRA_TUTOR_ID, -1);
        if (tutorId <= 0) {
            Tutor currentTutor = SessionHelper.getCurrentTutor(this, dbHelper);
            if (currentTutor != null) {
                tutorId = currentTutor.getTutor_id();
            } else {
                tutorId = 1;
            }
        }

        studentId = getIntent().getIntExtra(TuitionActivity.EXTRA_STUDENT_ID, -1);
        if (studentId <= 0) {
            String strId = getIntent().getStringExtra(TuitionActivity.EXTRA_STUDENT_ID);
            if (!TextUtils.isEmpty(strId)) {
                try {
                    studentId = Integer.parseInt(strId);
                } catch (NumberFormatException ignored) {}
            }
        }

        monthYear = getIntent().getStringExtra(TuitionActivity.EXTRA_MONTH_YEAR);
        if (monthYear == null || monthYear.isEmpty()) {
            monthYear = new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());
        }

        initResultLauncher();
        initViews();

        loadDetail();
        loadTutorQrCode();
    }

    private void initViews() {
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
        btnPreviewReceipt = findViewById(R.id.btnPreviewReceipt);

        layoutEmptyQr = findViewById(R.id.layoutEmptyQr);
        layoutQrContainer = findViewById(R.id.layoutQrContainer);
        ivQrCode = findViewById(R.id.ivQrCode);
        tvBankInfoText = findViewById(R.id.tvBankInfoText);
        btnAddQr = findViewById(R.id.btnAddQr);
        btnChangeQr = findViewById(R.id.btnChangeQr);
        btnShareQr = findViewById(R.id.btnShareQr);

        RecyclerView rvSessions = findViewById(R.id.rvTuitionSessions);
        rvSessions.setLayoutManager(new LinearLayoutManager(this));
        sessionAdapter = new TuitionSessionAdapter();
        rvSessions.setAdapter(sessionAdapter);

        btnBackDetail.setOnClickListener(v -> finish());
        btnDetailConfirmPaid.setOnClickListener(v -> confirmPaid());
        btnDetailSendEmail.setOnClickListener(v -> sendStudentEmail());
        btnPreviewReceipt.setOnClickListener(v -> previewTuitionReceipt());

        btnAddQr.setOnClickListener(v -> qrGalleryLauncher.launch("image/*"));
        btnChangeQr.setOnClickListener(v -> qrGalleryLauncher.launch("image/*"));
        btnShareQr.setOnClickListener(v -> shareTutorQr());
    }

    private void initResultLauncher() {
        qrGalleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        saveQrImageToInternalStorage(uri);
                    }
                }
        );
    }

    private File getTutorQrFile() {
        File dir = new File(getFilesDir(), "tutor_qr");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, "qr_tutor_" + tutorId + ".jpg");
    }

    private File getBankInfoFile() {
        File dir = new File(getFilesDir(), "tutor_qr");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, "bank_info_" + tutorId + ".txt");
    }

    private void saveQrImageToInternalStorage(Uri sourceUri) {
        File qrFile = getTutorQrFile();
        try (InputStream in = getContentResolver().openInputStream(sourceUri);
             OutputStream out = new FileOutputStream(qrFile)) {
            if (in == null) return;
            byte[] buffer = new byte[4096];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
            Toast.makeText(this, "Đã lưu mã QR nhận học phí của gia sư thành công!", Toast.LENGTH_SHORT).show();
            promptOptionalBankInfo();
        } catch (IOException e) {
            Toast.makeText(this, "Không lưu được ảnh mã QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void promptOptionalBankInfo() {
        EditText input = new EditText(this);
        input.setHint("Ví dụ: MB Bank · 0123456789 · NGUYEN THU HA");

        String currentText = readBankInfoText();
        if (currentText != null) input.setText(currentText);

        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setPadding(48, 16, 48, 0);
        wrapper.addView(input);

        new AlertDialog.Builder(this)
                .setTitle("Thông tin ngân hàng (Tùy chọn)")
                .setMessage("Nhập thông tin Ngân hàng, Số tài khoản, Chủ tài khoản để hiển thị bên dưới QR:")
                .setView(wrapper)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String info = input.getText().toString().trim();
                    if (!info.isEmpty()) {
                        try (FileWriter writer = new FileWriter(getBankInfoFile())) {
                            writer.write(info);
                        } catch (IOException ignored) {}
                    }
                    loadTutorQrCode();
                })
                .setNegativeButton("Bỏ qua", (dialog, which) -> loadTutorQrCode())
                .show();
    }

    private String readBankInfoText() {
        File file = getBankInfoFile();
        if (!file.exists()) return null;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            return reader.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private void loadTutorQrCode() {
        File qrFile = getTutorQrFile();
        if (qrFile.exists() && qrFile.length() > 0) {
            Bitmap bitmap = BitmapFactory.decodeFile(qrFile.getAbsolutePath());
            if (bitmap != null) {
                ivQrCode.setImageBitmap(bitmap);

                String bankText = readBankInfoText();
                if (bankText != null && !bankText.isEmpty()) {
                    tvBankInfoText.setText(bankText);
                    tvBankInfoText.setVisibility(View.VISIBLE);
                } else {
                    Tutor t = dbHelper.getTutorByUid(SessionHelper.getFirebaseUid(this));
                    String name = (t != null && t.getFullName() != null) ? t.getFullName() : "Gia sư";
                    tvBankInfoText.setText("Gia sư: " + name + " · Quét mã QR chuyển khoản");
                    tvBankInfoText.setVisibility(View.VISIBLE);
                }

                layoutQrContainer.setVisibility(View.VISIBLE);
                layoutEmptyQr.setVisibility(View.GONE);
                return;
            }
        }
        layoutQrContainer.setVisibility(View.GONE);
        layoutEmptyQr.setVisibility(View.VISIBLE);
    }

    private void shareTutorQr() {
        File qrFile = getTutorQrFile();
        if (!qrFile.exists()) {
            Toast.makeText(this, "Chưa có ảnh mã QR để chia sẻ", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri qrUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", qrFile);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, qrUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Chia sẻ mã QR gia sư qua..."));
        } catch (Exception e) {
            Toast.makeText(this, "Không thể chia sẻ mã QR: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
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

    private void previewTuitionReceipt() {
        if (taughtSessions == null || taughtSessions.isEmpty()) {
            Toast.makeText(this, "Tháng này chưa có buổi học hoàn thành để lập phiếu học phí", Toast.LENGTH_LONG).show();
            return;
        }

        Tutor currentTutor = SessionHelper.getCurrentTutor(this, dbHelper);
        File receiptPng = TuitionReceiptGenerator.generateReceiptPng(
                this, currentStudent, currentTuition, taughtSessions,
                currentTutor, getTutorQrFile(), getBankInfoFile()
        );

        if (receiptPng == null || !receiptPng.exists()) {
            Toast.makeText(this, "Không thể tạo ảnh phiếu học phí", Toast.LENGTH_SHORT).show();
            return;
        }

        Bitmap previewBm = BitmapFactory.decodeFile(receiptPng.getAbsolutePath());
        ImageView previewIv = new ImageView(this);
        previewIv.setAdjustViewBounds(true);
        previewIv.setImageBitmap(previewBm);
        previewIv.setPadding(24, 24, 24, 24);

        new AlertDialog.Builder(this)
                .setTitle("Xem trước phiếu học phí")
                .setView(previewIv)
                .setPositiveButton("Gửi Email phụ huynh", (dialog, which) -> sendStudentEmail())
                .setNeutralButton("Chia sẻ phiếu", (dialog, which) -> shareReceiptImage(receiptPng))
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void shareReceiptImage(File receiptFile) {
        if (receiptFile == null || !receiptFile.exists()) {
            Toast.makeText(this, "Không có file phiếu học phí để chia sẻ", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri pngUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", receiptFile);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, pngUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Chia sẻ phiếu học phí qua..."));
        } catch (Exception e) {
            Toast.makeText(this, "Không thể chia sẻ ảnh phiếu: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void sendStudentEmail() {
        if (taughtSessions == null || taughtSessions.isEmpty()) {
            Toast.makeText(this, "Tháng này chưa có buổi học hoàn thành để lập phiếu học phí", Toast.LENGTH_LONG).show();
            return;
        }

        String parentEmail = currentStudent.getParentEmail();
        if (parentEmail == null || parentEmail.trim().isEmpty()) {
            Toast.makeText(this, "Học sinh chưa có địa chỉ Email phụ huynh", Toast.LENGTH_LONG).show();
            return;
        }

        Tutor currentTutor = SessionHelper.getCurrentTutor(this, dbHelper);
        File receiptPng = TuitionReceiptGenerator.generateReceiptPng(
                this, currentStudent, currentTuition, taughtSessions,
                currentTutor, getTutorQrFile(), getBankInfoFile()
        );

        if (receiptPng == null || !receiptPng.exists()) {
            Toast.makeText(this, "Không thể tạo ảnh phiếu học phí đính kèm", Toast.LENGTH_SHORT).show();
            return;
        }

        String emailRecipient = parentEmail.trim();
        String subject = "Phiếu học phí tháng " + monthYear + " – " + currentStudent.getFullName();

        String body = "Kính gửi phụ huynh học sinh " + currentStudent.getFullName() + ",\n\n"
                + "Gia sư xin gửi phiếu học phí tháng " + monthYear + " của học sinh " + currentStudent.getFullName()
                + " (Lớp/Môn: " + currentStudent.getGradeSubject() + ").\n\n"
                + "Phụ huynh vui lòng xem phiếu học phí đính kèm để theo dõi chi tiết các buổi học, tổng học phí và thông tin thanh toán.\n\n"
                + "Trân trọng cảm ơn phụ huynh!\n"
                + "GiaSư Mate";

        Uri pngUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", receiptPng);

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("image/png");
        intent.putExtra(Intent.EXTRA_EMAIL, new String[]{emailRecipient});
        intent.putExtra("address", emailRecipient);
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        intent.putExtra(Intent.EXTRA_TEXT, body);
        intent.putExtra(Intent.EXTRA_STREAM, pngUri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        try {
            startActivity(Intent.createChooser(intent, "Gửi phiếu học phí qua Email..."));
        } catch (ActivityNotFoundException e) {
            showEmailFallbackDialog(subject, body);
        }
    }

    private void showEmailFallbackDialog(String subject, String bodyText) {
        new AlertDialog.Builder(this)
                .setTitle("Thông báo học phí")
                .setMessage("Không tìm thấy ứng dụng Email trên thiết bị. Bạn có thể sao chép nội dung dưới đây để gửi cho phụ huynh:\n\n" + bodyText)
                .setPositiveButton("Sao chép nội dung", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        ClipData clip = ClipData.newPlainText("Thông báo học phí", bodyText);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(this, "Đã sao chép nội dung học phí vào bộ nhớ tạm!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private String formatMoney(double amount) {
        return currencyFormat.format(Math.round(amount)) + "đ";
    }
}
