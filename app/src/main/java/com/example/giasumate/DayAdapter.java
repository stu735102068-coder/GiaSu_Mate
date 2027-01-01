package com.example.giasumate;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class DayAdapter extends RecyclerView.Adapter<DayAdapter.ViewHolder> {

    public interface OnDayClickListener {
        void onDayClick(DayModel day);
    }

    private final Context context;
    private final List<DayModel> dayList;
    private final OnDayClickListener listener;

    public DayAdapter(Context context, List<DayModel> dayList, OnDayClickListener listener) {
        this.context = context;
        this.dayList = dayList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_day_calendar, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        DayModel day = dayList.get(position);

        holder.tvThu.setText(day.getThu());
        holder.tvNgay.setText(day.getNgay());

        if (day.isSelected()) {
            holder.container.setBackgroundResource(R.drawable.bg_selected_day);
            holder.tvThu.setTextColor(ContextCompat.getColor(context, R.color.white));
            holder.tvNgay.setTextColor(ContextCompat.getColor(context, R.color.white));
            setDotColor(holder.vDayDot, ContextCompat.getColor(context, R.color.white));
        } else {
            holder.container.setBackgroundResource(R.drawable.bg_unselected_day);
            holder.tvThu.setTextColor(ContextCompat.getColor(context, R.color.gray_subtitle));
            holder.tvNgay.setTextColor(ContextCompat.getColor(context, R.color.navy_text));
            setDotColor(holder.vDayDot, ContextCompat.getColor(context, R.color.gray_border));
        }

        holder.itemView.setOnClickListener(v -> {
            int adapterPos = holder.getAdapterPosition();
            if (adapterPos != RecyclerView.NO_POSITION) {
                for (int i = 0; i < dayList.size(); i++) {
                    dayList.get(i).setSelected(i == adapterPos);
                }
                notifyDataSetChanged();
                if (listener != null) {
                    listener.onDayClick(dayList.get(adapterPos));
                }
            }
        });
    }

    private void setDotColor(View view, int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        view.setBackground(drawable);
    }

    @Override
    public int getItemCount() {
        return dayList != null ? dayList.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout container;
        TextView tvThu;
        TextView tvNgay;
        View vDayDot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            container = itemView.findViewById(R.id.llDayContainer);
            tvThu = itemView.findViewById(R.id.tvThu);
            tvNgay = itemView.findViewById(R.id.tvNgay);
            vDayDot = itemView.findViewById(R.id.vDayDot);
        }
    }
}