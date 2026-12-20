package com.example.giasumate;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

public class SessionAdapter extends ArrayAdapter<Session> {

    private final Context context;
    private final int resource;

    public SessionAdapter(@NonNull Context context, int resource, @NonNull List<Session> sessionList) {
        super(context, resource, sessionList);
        this.context = context;
        this.resource = resource;
    }

    public SessionAdapter(@NonNull Context context, @NonNull List<Session> sessionList) {
        super(context, R.layout.item_session, sessionList);
        this.context = context;
        this.resource = R.layout.item_session;
    }

    static class ViewHolder {
        TextView tvGioBatDau;
        TextView tvGioKetThuc;
        TextView tvMonHoc;
        TextView tvHocSinh;
        TextView tvDiaChi;
        TextView tvTrangThai;
        View vTimelineDot;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;

        // Inflate layout XML thành đối tượng View nếu convertView chưa được khởi tạo
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(resource, parent, false);
            holder = new ViewHolder();

            // Ánh xạ các thành phần findViewById()
            holder.tvGioBatDau = convertView.findViewById(R.id.tvGioBatDau);
            holder.tvGioKetThuc = convertView.findViewById(R.id.tvGioKetThuc);
            holder.tvMonHoc = convertView.findViewById(R.id.tvMonHoc);
            holder.tvHocSinh = convertView.findViewById(R.id.tvHocSinh);
            holder.tvDiaChi = convertView.findViewById(R.id.tvDiaChi);
            holder.tvTrangThai = convertView.findViewById(R.id.tvTrangThai);
            holder.vTimelineDot = convertView.findViewById(R.id.vTimelineDot);

            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        // Lấy buổi dạy tại vị trí đang xử lý bằng getItem(position)
        Session session = getItem(position);

        if (session != null) {
            // Gán nội dung từ đối tượng buổi dạy bằng setText()
            holder.tvGioBatDau.setText(session.getStartTime());
            holder.tvGioKetThuc.setText(session.getEndTime());
            holder.tvMonHoc.setText(session.getSubject());
            holder.tvHocSinh.setText(session.getStudentName());
            holder.tvDiaChi.setText(session.getAddress());
            holder.tvTrangThai.setText(session.getStatus());

            // Kiểm tra trạng thái và xác định màu sắc bằng if...else theo đúng mã màu đề xuất
            String status = session.getStatus() != null ? session.getStatus() : "";

            if ("Đã dạy".equalsIgnoreCase(status)) {
                // Mã màu #287E79 cho Đã dạy
                int colorCompleted = Color.parseColor("#287E79");
                holder.tvTrangThai.setBackgroundResource(R.drawable.bg_status_completed);
                holder.tvTrangThai.setTextColor(Color.WHITE);
                setDotColor(holder.vTimelineDot, colorCompleted);
            } else if ("Nghỉ bù".equalsIgnoreCase(status)) {
                // Mã màu #B77723 cho Nghỉ bù
                int colorRescheduled = Color.parseColor("#B77723");
                holder.tvTrangThai.setBackgroundResource(R.drawable.bg_status_rescheduled);
                holder.tvTrangThai.setTextColor(colorRescheduled);
                setDotColor(holder.vTimelineDot, colorRescheduled);
            } else {
                // Mã màu #193753 cho Sắp tới (hoặc mặc định)
                int colorUpcoming = Color.parseColor("#193753");
                holder.tvTrangThai.setBackgroundResource(R.drawable.bg_status_upcoming);
                holder.tvTrangThai.setTextColor(colorUpcoming);
                setDotColor(holder.vTimelineDot, colorUpcoming);
            }
        }

        return convertView;
    }

    private void setDotColor(View view, int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        view.setBackground(drawable);
    }
}