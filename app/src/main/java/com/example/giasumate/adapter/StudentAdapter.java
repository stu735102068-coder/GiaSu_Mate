package com.example.giasumate.adapter;

import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.model.Student;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.StudentViewHolder> {

    public interface OnStudentClickListener {
        void onStudentClick(Student student);
    }

    private final Context context;
    private final List<Student> studentList = new ArrayList<>();
    private final OnStudentClickListener listener;

    public StudentAdapter(Context context, OnStudentClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setStudents(List<Student> students) {
        studentList.clear();
        if (students != null) {
            studentList.addAll(students);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StudentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_student, parent, false);
        return new StudentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StudentViewHolder holder, int position) {
        Student student = studentList.get(position);

        holder.tvStudentName.setText(
                student.getFullName() != null && !student.getFullName().trim().isEmpty()
                        ? student.getFullName().trim()
                        : "Chưa có tên"
        );

        holder.tvGradeSubject.setText(
                student.getGradeSubject() != null && !student.getGradeSubject().trim().isEmpty()
                        ? student.getGradeSubject().trim()
                        : "Chưa cập nhật lớp/môn"
        );

        holder.tvFeePerSession.setText(formatFee(student.getFeePerSession()) + " / buổi");

        String status = student.getStatus() != null ? student.getStatus().trim() : "Đang học";
        holder.tvStatusBadge.setText(status);
        if ("Tạm nghỉ".equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_paused);
            holder.tvStatusBadge.setTextColor(Color.parseColor("#B26A00"));
        } else {
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_active);
            holder.tvStatusBadge.setTextColor(Color.parseColor("#1565C0"));
        }

        bindAvatar(holder.imgAvatar, student.getAvatarUri());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onStudentClick(student);
            }
        });
    }

    @Override
    public int getItemCount() {
        return studentList.size();
    }

    private void bindAvatar(ImageView imageView, String avatarUri) {
        imageView.setImageResource(R.drawable.ic_student_avatar_default);
        if (avatarUri == null || avatarUri.trim().isEmpty()) {
            return;
        }
        try {
            Uri uri = Uri.parse(avatarUri.trim());
            imageView.setImageURI(uri);
            if (imageView.getDrawable() == null) {
                imageView.setImageResource(R.drawable.ic_student_avatar_default);
            }
        } catch (Exception ignored) {
            imageView.setImageResource(R.drawable.ic_student_avatar_default);
        }
    }

    private String formatFee(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.getDefault());
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,###", symbols);
        return (amount > 0 ? df.format(amount) : "0") + "đ";
    }

    static class StudentViewHolder extends RecyclerView.ViewHolder {
        ImageView imgAvatar;
        TextView tvStudentName;
        TextView tvGradeSubject;
        TextView tvFeePerSession;
        TextView tvStatusBadge;

        StudentViewHolder(@NonNull View itemView) {
            super(itemView);
            imgAvatar = itemView.findViewById(R.id.imgAvatar);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvGradeSubject = itemView.findViewById(R.id.tvGradeSubject);
            tvFeePerSession = itemView.findViewById(R.id.tvFeePerSession);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
        }
    }
}