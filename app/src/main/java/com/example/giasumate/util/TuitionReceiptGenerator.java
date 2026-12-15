package com.example.giasumate.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.giasumate.R;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class TuitionReceiptGenerator {

    public static File generateReceiptPng(
            Context context,
            Student student,
            Tuition tuition,
            List<Session> taughtSessions,
            Tutor tutor,
            File qrFile,
            File bankInfoFile
    ) {
        if (context == null || student == null || tuition == null) return null;

        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.layout_tuition_receipt, null, false);

        TextView tvReceiptTitle = view.findViewById(R.id.tvReceiptTitle);
        TextView tvReceiptParentName = view.findViewById(R.id.tvReceiptParentName);
        TextView tvReceiptStudentName = view.findViewById(R.id.tvReceiptStudentName);
        TextView tvReceiptGradeSubject = view.findViewById(R.id.tvReceiptGradeSubject);

        LinearLayout layoutReceiptSessions = view.findViewById(R.id.layoutReceiptSessions);
        TextView tvReceiptSessionSummary = view.findViewById(R.id.tvReceiptSessionSummary);
        TextView tvReceiptTotalAmount = view.findViewById(R.id.tvReceiptTotalAmount);
        TextView tvReceiptStatus = view.findViewById(R.id.tvReceiptStatus);

        ImageView ivReceiptQr = view.findViewById(R.id.ivReceiptQr);
        TextView tvReceiptBankDetails = view.findViewById(R.id.tvReceiptBankDetails);

        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));

        // Bind Header
        tvReceiptTitle.setText("PHIẾU HỌC PHÍ · THÁNG " + tuition.getMonthYear());
        tvReceiptParentName.setText("Kính gửi phụ huynh: "
                + (student.getParentName() != null && !student.getParentName().trim().isEmpty() ? student.getParentName() : "—"));
        tvReceiptStudentName.setText("Học sinh: " + student.getFullName());
        tvReceiptGradeSubject.setText("Lớp/Môn: " + student.getGradeSubject());

        // Bind List of Taught Sessions
        layoutReceiptSessions.removeAllViews();
        if (taughtSessions != null && !taughtSessions.isEmpty()) {
            for (int i = 0; i < taughtSessions.size(); i++) {
                Session s = taughtSessions.get(i);
                View row = inflater.inflate(R.layout.item_receipt_session, layoutReceiptSessions, false);
                TextView tvDate = row.findViewById(R.id.tvReceiptSessionDate);
                TextView tvTopic = row.findViewById(R.id.tvReceiptSessionTopic);
                TextView tvTime = row.findViewById(R.id.tvReceiptSessionTime);
                TextView tvFee = row.findViewById(R.id.tvReceiptSessionFee);

                tvDate.setText(formatDateShort(s.getSessionDate()));
                String topicText = (s.getLessonContent() != null && !s.getLessonContent().trim().isEmpty())
                        ? s.getLessonContent().trim()
                        : ("Bài học " + (i + 1));
                tvTopic.setText(topicText);

                String timeText = (s.getStartTime() != null && s.getEndTime() != null)
                        ? (s.getStartTime() + " - " + s.getEndTime())
                        : "";
                tvTime.setText(timeText);

                tvFee.setText(nf.format(Math.round(student.getFeePerSession())) + "đ");
                layoutReceiptSessions.addView(row);
            }
        } else {
            TextView emptyTv = new TextView(context);
            emptyTv.setText("Chưa có buổi học nào có trạng thái 'Đã dạy'");
            emptyTv.setTextColor(Color.GRAY);
            emptyTv.setPadding(0, 16, 0, 16);
            layoutReceiptSessions.addView(emptyTv);
        }

        // Bind Summary
        tvReceiptSessionSummary.setText("Tổng: " + tuition.getTotalSessions() + " buổi (" + nf.format(Math.round(student.getFeePerSession())) + "đ/buổi)");
        tvReceiptTotalAmount.setText(nf.format(Math.round(tuition.getTotalAmount())) + "đ");

        if (tuition.getIsPaid() == 1) {
            String paidText = "Đã thu";
            if (tuition.getPaidDate() != null && !tuition.getPaidDate().isEmpty()) {
                paidText += " (" + tuition.getPaidDate() + ")";
            }
            tvReceiptStatus.setText(paidText);
            tvReceiptStatus.setTextColor(Color.parseColor("#137333"));
        } else {
            tvReceiptStatus.setText("Chưa thu");
            tvReceiptStatus.setTextColor(Color.parseColor("#B06000"));
        }

        // Bind QR & Bank details
        if (qrFile != null && qrFile.exists() && qrFile.length() > 0) {
            Bitmap bm = BitmapFactory.decodeFile(qrFile.getAbsolutePath());
            if (bm != null) {
                ivReceiptQr.setImageBitmap(bm);
                ivReceiptQr.setVisibility(View.VISIBLE);
            } else {
                ivReceiptQr.setVisibility(View.GONE);
            }
        } else {
            ivReceiptQr.setVisibility(View.GONE);
        }

        String bankInfo = readBankInfoText(bankInfoFile);
        if (bankInfo != null && !bankInfo.trim().isEmpty()) {
            tvReceiptBankDetails.setText(bankInfo);
        } else if (qrFile != null && qrFile.exists()) {
            String tutorName = (tutor != null && tutor.getFullName() != null) ? tutor.getFullName() : "Gia sư";
            tvReceiptBankDetails.setText("Gia sư: " + tutorName + " · Quét mã QR để chuyển khoản");
        } else {
            tvReceiptBankDetails.setText("Gia sư chưa cập nhật mã QR thanh toán");
        }

        // Measure & Render Bitmap
        int width = 800; // Standard 800px width for share
        int widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
        int heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        view.measure(widthMeasureSpec, heightMeasureSpec);
        int height = view.getMeasuredHeight();
        view.layout(0, 0, width, height);

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        view.draw(canvas);

        // Save to cache directory
        File cacheDir = new File(context.getCacheDir(), "tuition_receipts");
        if (!cacheDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cacheDir.mkdirs();
        }

        String safeMonthYear = tuition.getMonthYear().replace("/", "_");
        File outFile = new File(cacheDir, "PhieuHocPhi_" + student.getStudent_id() + "_" + safeMonthYear + ".png");

        try (FileOutputStream out = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            return outFile;
        } catch (IOException e) {
            return null;
        }
    }

    private static String formatDateShort(String fullDate) {
        if (fullDate == null || fullDate.isEmpty()) return "";
        String[] parts = fullDate.split("-");
        if (parts.length == 3) { // YYYY-MM-DD
            return parts[2] + "/" + parts[1];
        }
        return fullDate;
    }

    private static String readBankInfoText(File file) {
        if (file == null || !file.exists()) return null;
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(line.trim());
            }
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }
}
