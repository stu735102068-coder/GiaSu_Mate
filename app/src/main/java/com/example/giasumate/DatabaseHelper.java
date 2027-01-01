package com.example.giasumate;

import android.content.Context;

/**
 * Lớp kế thừa từ com.example.giasumate.database.DatabaseHelper
 * Đảm bảo toàn bộ ứng dụng (Lịch dạy, Học phí, Bài tập, Học sinh, Auth, Dashboard)
 * truy vấn trên CÙNG 1 CƠ SỞ DỮ LIỆU DUY NHẤT (giasumate.db - 5 bảng chuẩn).
 */
public class DatabaseHelper extends com.example.giasumate.database.DatabaseHelper {

    public DatabaseHelper(Context context) {
        super(context);
    }
}
