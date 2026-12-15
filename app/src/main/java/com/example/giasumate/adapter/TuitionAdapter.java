package com.example.giasumate.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.giasumate.R;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TuitionAdapter extends RecyclerView.Adapter<TuitionAdapter.TuitionViewHolder> {

    public static class TuitionItem {
        public final Student student;
        public final Tuition tuition;

        public TuitionItem(Student student, Tuition tuition) {
            this.student = student;
            this.tuition = tuition;
        }
    }

    public interface OnTuitionActionListener {
        void onItemClick(TuitionItem item);
        void onConfirmPaidClick(TuitionItem item);
    }

    private final List<TuitionItem> items = new ArrayList<>();
    private final OnTuitionActionListener listener;
    private final NumberFormat currencyFormat = NumberFormat.getInstance(new Locale("vi", "VN"));

    public TuitionAdapter(OnTuitionActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<TuitionItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TuitionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tuition, parent, false);
        return new TuitionViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TuitionViewHolder holder, int position) {
        TuitionItem item = items.get(position);
        Student s = item.student;
        Tuition t = item.tuition;

        holder.tvStudentName.setText(s.getFullName());
        holder.tvGradeSubject.setText(s.getGradeSubject());

        int sessions = t.getTotalSessions();
        double feePerSession = s.getFeePerSession();
        double total = t.getTotalAmount();

        holder.tvSessionFormula.setText(sessions + " buổi x " + formatMoney(feePerSession));
        holder.tvItemTotalAmount.setText(formatMoney(total));

        boolean paid = t.getIsPaid() == 1;
        if (paid) {
            holder.tvPaymentBadge.setText("Đã thu");
            holder.tvPaymentBadge.setTextColor(Color.parseColor("#137333"));
            holder.tvPaymentBadge.setBackgroundColor(Color.parseColor("#E6F4EA"));
            holder.btnConfirmPaid.setVisibility(View.GONE);

            if (t.getPaidDate() != null && !t.getPaidDate().isEmpty()) {
                holder.tvPaidDateInfo.setVisibility(View.VISIBLE);
                holder.tvPaidDateInfo.setText("Đã thu ngày: " + t.getPaidDate());
            } else {
                holder.tvPaidDateInfo.setVisibility(View.GONE);
            }
        } else {
            holder.tvPaymentBadge.setText("Chưa thu");
            holder.tvPaymentBadge.setTextColor(Color.parseColor("#B06000"));
            holder.tvPaymentBadge.setBackgroundColor(Color.parseColor("#FEF7E0"));
            holder.tvPaidDateInfo.setVisibility(View.GONE);
            holder.btnConfirmPaid.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(item);
        });

        holder.btnConfirmPaid.setOnClickListener(v -> {
            if (listener != null) listener.onConfirmPaidClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatMoney(double amount) {
        return currencyFormat.format(Math.round(amount)) + "đ";
    }

    static class TuitionViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentName, tvGradeSubject, tvPaymentBadge, tvSessionFormula, tvItemTotalAmount, tvPaidDateInfo;
        MaterialButton btnConfirmPaid;

        TuitionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentName = itemView.findViewById(R.id.tvStudentName);
            tvGradeSubject = itemView.findViewById(R.id.tvGradeSubject);
            tvPaymentBadge = itemView.findViewById(R.id.tvPaymentBadge);
            tvSessionFormula = itemView.findViewById(R.id.tvSessionFormula);
            tvItemTotalAmount = itemView.findViewById(R.id.tvItemTotalAmount);
            tvPaidDateInfo = itemView.findViewById(R.id.tvPaidDateInfo);
            btnConfirmPaid = itemView.findViewById(R.id.btnConfirmPaid);
        }
    }
}