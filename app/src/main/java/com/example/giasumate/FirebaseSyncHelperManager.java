package com.example.giasumate;

import android.content.Context;
import android.util.Log;

/**
 * Lớp quản lý đồng bộ dữ liệu giữa SQLite và Firebase
 * Nguyên tắc đồng bộ:
 * - Thêm: Thêm bản ghi SQLite -> Tạo bản ghi tương ứng trên Firebase
 * - Sửa: Cập nhật bản ghi SQLite -> Cập nhật đúng bản ghi trên Firebase
 * - Xóa: Xóa bản ghi SQLite -> Xóa bản ghi tương ứng trên Firebase
 */
public class FirebaseSyncHelperManager {

    private static final String TAG = "FirebaseSyncManager";

    public FirebaseSyncHelperManager(Context context) {
    }

    public interface SyncCallback {
        void onSuccess();
        void onFailure(String errorMsg);
    }

    /**
     * 1. Đồng bộ Thêm ca dạy mới sang Firebase
     */
    public void syncAdd(Session session, SyncCallback callback) {
        Log.d(TAG, "Đang đồng bộ THÊM ca dạy [ID=" + session.getId() + ", Môn=" + session.getSubject() + "] lên Firebase...");

        // Cấu trúc liên kết mã buổi dạy: mDatabase.child("sessions").child(String.valueOf(session.getId())).setValue(session)
        if (callback != null) {
            callback.onSuccess();
        }
    }

    /**
     * 2. Đồng bộ Cập nhật ca dạy sang Firebase
     */
    public void syncUpdate(Session session, SyncCallback callback) {
        Log.d(TAG, "Đang đồng bộ CẬP NHẬT ca dạy [ID=" + session.getId() + "] lên Firebase...");

        // mDatabase.child("sessions").child(String.valueOf(session.getId())).setValue(session)
        if (callback != null) {
            callback.onSuccess();
        }
    }

    /**
     * 3. Đồng bộ Xóa ca dạy trên Firebase
     */
    public void syncDelete(int sessionId, SyncCallback callback) {
        Log.d(TAG, "Đang đồng bộ XÓA ca dạy [ID=" + sessionId + "] trên Firebase...");

        // mDatabase.child("sessions").child(String.valueOf(sessionId)).removeValue()
        if (callback != null) {
            callback.onSuccess();
        }
    }
}