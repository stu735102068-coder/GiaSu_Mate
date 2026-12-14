package com.example.giasumate.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.model.Session;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TuitionSessionAdapter extends RecyclerView.Adapter<TuitionSessionAdapter.SessionViewHolder> {

    private final List<Session> sessions = new ArrayList<>();
    private double feePerSession = 0;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    public void setData(List<Session> newSessions, double feePerSession) {
        sessions.clear();
        if (newSessions != null) {
            sessions.addAll(newSessions);
        }
        this.feePerSession = feePerSession;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tuition_session, parent, false);
        return new SessionViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        Session s = sessions.get(position);
        int index = position + 1;
        String timeRange = (s.getStartTime() != null && s.getEndTime() != null)
                ? (" (" + s.getStartTime() + " - " + s.getEndTime() + ")")
                : "";
        holder.tvSessionLineInfo.setText("Buổi " + index + " · " + s.getSessionDate() + timeRange + " · " + s.getStatus());
        holder.tvSessionFee.setText(currencyFormat.format(Math.round(feePerSession)) + "đ");
    }

    @Override
    public int getItemCount() {
        return sessions.size();
    }

    static class SessionViewHolder extends RecyclerView.ViewHolder {
        TextView tvSessionLineInfo, tvSessionFee;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSessionLineInfo = itemView.findViewById(R.id.tvSessionLineInfo);
            tvSessionFee = itemView.findViewById(R.id.tvSessionFee);
        }
    }
}