package com.example.giasumate.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;
import com.example.giasumate.model.Student;
import com.example.giasumate.util.ThumbnailLoader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HomeworkAdapter extends RecyclerView.Adapter<HomeworkAdapter.HomeworkViewHolder> {

    public interface OnHomeworkActionListener {
        void onHomeworkClick(Homework homework);

        void onHomeworkLongClick(Homework homework);
    }

    private final List<Homework> items = new ArrayList<>();
    private final Map<Integer, Student> studentMap = new HashMap<>();
    private final OnHomeworkActionListener listener;
    private String today = "";
    private String yesterday = "";

    public HomeworkAdapter(OnHomeworkActionListener listener) {
        this.listener = listener;
    }

    public void submit(List<Homework> homeworks, Map<Integer, Student> students, String today, String yesterday) {
        items.clear();
        items.addAll(homeworks);
        studentMap.clear();
        studentMap.putAll(students);
        this.today = today;
        this.yesterday = yesterday;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HomeworkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_homework, parent, false);
        return new HomeworkViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HomeworkViewHolder holder, int position) {
        Homework hw = items.get(position);
        Student student = studentMap.get(hw.getStudentId());
        String status = hw.getStatus();

        holder.tvTitle.setText(hw.getTitle());
        holder.tvStudent.setText(student != null ? student.getFullName() : "Học sinh không xác định");

        boolean overdue = HomeworkRules.isOverdue(status, hw.getDeadline(), today);
        if (HomeworkRules.STATUS_PENDING.equals(status)) {
            holder.tvMeta.setText("Hạn nộp: " + HomeworkRules.toDisplayDate(hw.getDeadline()));
            holder.tvMeta.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                    overdue ? R.color.status_danger : R.color.text_secondary));
        } else {
            holder.tvMeta.setText(HomeworkRules.submittedLabel(hw.getSubmittedAt(), today, yesterday));
            holder.tvMeta.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
        }

        applyStatusBadge(holder.tvStatus, status, overdue, HomeworkRules.listBadgeLabel(status));

        if (HomeworkRules.STATUS_GRADED.equals(status)) {
            holder.tvScore.setVisibility(View.VISIBLE);
            holder.tvScore.setText(HomeworkRules.formatScore(hw.getScore()) + "/10");
        } else {
            holder.tvScore.setVisibility(View.GONE);
        }

        String thumb = hw.getImageUri() != null ? hw.getImageUri() : hw.getAttachmentUri();
        ThumbnailLoader.load(holder.imgThumb, thumb, 240, R.drawable.ic_book);

        holder.itemView.setOnClickListener(v -> listener.onHomeworkClick(hw));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onHomeworkLongClick(hw);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static void applyStatusBadge(TextView badge, String status, boolean overdue, String text) {
        int bg;
        int color;
        if (HomeworkRules.STATUS_GRADED.equals(status)) {
            bg = R.drawable.bg_badge_graded;
            color = R.color.hw_graded_text;
        } else if (HomeworkRules.STATUS_SUBMITTED.equals(status)) {
            bg = R.drawable.bg_badge_submitted;
            color = R.color.hw_submitted_text;
        } else if (overdue) {
            bg = R.drawable.bg_badge_overdue;
            color = R.color.status_danger;
            text = text + " · Quá hạn";
        } else {
            bg = R.drawable.bg_badge_pending;
            color = R.color.hw_pending_text;
        }
        badge.setBackgroundResource(bg);
        badge.setTextColor(ContextCompat.getColor(badge.getContext(), color));
        badge.setText(text);
    }

    static class HomeworkViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgThumb;
        final TextView tvTitle;
        final TextView tvStudent;
        final TextView tvMeta;
        final TextView tvStatus;
        final TextView tvScore;

        HomeworkViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumb = itemView.findViewById(R.id.imgItemThumb);
            tvTitle = itemView.findViewById(R.id.tvItemTitle);
            tvStudent = itemView.findViewById(R.id.tvItemStudent);
            tvMeta = itemView.findViewById(R.id.tvItemMeta);
            tvStatus = itemView.findViewById(R.id.tvItemStatus);
            tvScore = itemView.findViewById(R.id.tvItemScore);
        }
    }
}
