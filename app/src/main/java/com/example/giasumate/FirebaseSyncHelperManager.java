package com.example.giasumate;

import android.content.Context;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

/**
 * Lớp quản lý đồng bộ dữ liệu giữa SQLite và Firebase Realtime Database
 * Cập nhật trực tiếp lên node GiaSuMate/{firebase_uid}/sessions/{sessionId}
 */
public class FirebaseSyncHelperManager {

    private static final String TAG = "FirebaseSyncManager";
    private static final String DB_URL = "https://giasu-mate-default-rtdb.asia-southeast1.firebasedatabase.app";

    private final DatabaseReference rootRef;

    public FirebaseSyncHelperManager(Context context) {
        this.rootRef = FirebaseDatabase.getInstance(DB_URL).getReference("GiaSuMate");
    }

    public interface SyncCallback {
        void onSuccess();
        void onFailure(String errorMsg);
    }

    /**
     * 1. Đồng bộ Thêm ca dạy mới sang Firebase
     */
    public void syncAdd(Session session, SyncCallback callback) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || session == null) {
            Log.w(TAG, "Chưa đăng nhập hoặc ca dạy không hợp lệ");
            if (callback != null) callback.onFailure("Chưa đăng nhập tài khoản Firebase");
            return;
        }

        String uid = currentUser.getUid();
        Log.d(TAG, "Đang đồng bộ THÊM ca dạy [ID=" + session.getId() + ", Môn=" + session.getSubject() + "] lên Firebase...");

        rootRef.child(uid)
                .child("sessions")
                .child(String.valueOf(session.getId()))
                .setValue(session)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Đã đồng bộ THÊM ca dạy thành công");
                        if (callback != null) callback.onSuccess();
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Lỗi ghi Firebase";
                        Log.e(TAG, "Đồng bộ THÊM ca dạy thất bại: " + err);
                        if (callback != null) callback.onFailure(err);
                    }
                });
    }

    /**
     * 2. Đồng bộ Cập nhật ca dạy, điểm danh, bài giảng & nhận xét sang Firebase theo đúng ID
     */
    public void syncUpdate(Session session, SyncCallback callback) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null || session == null) {
            Log.w(TAG, "Chưa đăng nhập hoặc ca dạy không hợp lệ");
            if (callback != null) callback.onFailure("Chưa đăng nhập tài khoản Firebase");
            return;
        }

        String uid = currentUser.getUid();
        Log.d(TAG, "Đang đồng bộ CẬP NHẬT ca dạy [ID=" + session.getId() + "] lên Firebase...");

        rootRef.child(uid)
                .child("sessions")
                .child(String.valueOf(session.getId()))
                .setValue(session)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Đã đồng bộ CẬP NHẬT ca dạy thành công");
                        if (callback != null) callback.onSuccess();
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Lỗi ghi Firebase";
                        Log.e(TAG, "Đồng bộ CẬP NHẬT ca dạy thất bại: " + err);
                        if (callback != null) callback.onFailure(err);
                    }
                });
    }

    /**
     * 3. Đồng bộ Xóa ca dạy trên Firebase
     */
    public void syncDelete(int sessionId, SyncCallback callback) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Log.w(TAG, "Chưa đăng nhập Firebase");
            if (callback != null) callback.onFailure("Chưa đăng nhập tài khoản Firebase");
            return;
        }

        String uid = currentUser.getUid();
        Log.d(TAG, "Đang đồng bộ XÓA ca dạy [ID=" + sessionId + "] trên Firebase...");

        rootRef.child(uid)
                .child("sessions")
                .child(String.valueOf(sessionId))
                .removeValue()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Đã xóa ca dạy trên Firebase thành công");
                        if (callback != null) callback.onSuccess();
                    } else {
                        String err = task.getException() != null ? task.getException().getMessage() : "Lỗi xóa Firebase";
                        Log.e(TAG, "Xóa ca dạy trên Firebase thất bại: " + err);
                        if (callback != null) callback.onFailure(err);
                    }
                });
    }
}
