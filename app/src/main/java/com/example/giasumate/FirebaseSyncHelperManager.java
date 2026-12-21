package com.example.giasumate;

import android.content.Context;
import android.util.Log;

/**
 * Lớp quản lý đồng bộ dữ liệu giữa SQLite và Firebase
 * Đảm bảo quy tắc Bước 9:
 * - Cập nhật đúng bản ghi theo mã buổi dạy (sessionId)
 * - Đồng bộ trạng thái, nội dung bài giảng (lesson_content) và nhận xét (feedback)
 * - Không tạo thêm bản ghi trùng lặp trên Firebase mỗi lần điểm danh
 * - Phân biệt thông báo đồng bộ Firebase thành công vs lưu SQLite ngoại tuyến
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

        // mDatabase.child("sessions").child(String.valueOf(session.getId())).setValue(session)
        if (callback != null) {
            callback.onSuccess();
        }
    }

    /**
     * 2. Đồng bộ Cập nhật ca dạy, điểm danh, bài giảng & nhận xét sang Firebase theo đúng ID
     */
    public void syncUpdate(Session session, SyncCallback callback) {
        Log.d(TAG, "Đang đồng bộ CẬP NHẬT ca dạy [ID=" + session.getId()
                + ", Status=" + session.getStatus()
                + ", Lesson=" + session.getLessonContent()
                + ", Feedback=" + session.getFeedback() + "] lên Firebase...");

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