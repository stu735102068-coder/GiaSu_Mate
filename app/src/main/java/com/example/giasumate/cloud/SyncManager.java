package com.example.giasumate.cloud;

import androidx.annotation.NonNull;

import com.example.giasumate.database.DatabaseHelper;
import com.example.giasumate.model.Homework;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class SyncManager {

    private final DatabaseReference rootRef;
    private final DatabaseHelper dbHelper;

    public interface SyncCallback {
        void onComplete(boolean success, String message);
    }

    public SyncManager(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
        // URL Firebase Realtime Database khu vực Singapore (asia-southeast1)
        this.rootRef = FirebaseDatabase.getInstance("https://giasu-mate-default-rtdb.asia-southeast1.firebasedatabase.app")
                .getReference("GiaSuMate");
    }

    private DatabaseReference getTutorNode(String firebaseUid) {
        return rootRef.child(firebaseUid);
    }

    // 1. Đồng bộ profile gia sư lên node GiaSuMate/{firebase_uid}/profile
    public void syncTutorProfile(Tutor tutor) {
        if (tutor == null || tutor.getFirebase_uid() == null) return;
        Map<String, Object> profileMap = new HashMap<>();
        profileMap.put("fullName", tutor.getFullName());
        profileMap.put("email", tutor.getEmail());
        profileMap.put("phone", tutor.getPhone());
        profileMap.put("subject", tutor.getSubject());
        getTutorNode(tutor.getFirebase_uid()).child("profile").setValue(profileMap);
    }

    // 2. Đồng bộ / Xóa Student
    public void syncStudent(String firebaseUid, Student student) {
        if (firebaseUid == null || student == null) return;
        getTutorNode(firebaseUid).child("students")
                .child(String.valueOf(student.getStudent_id()))
                .setValue(student);
    }

    public void deleteStudentNode(String firebaseUid, int studentId) {
        if (firebaseUid == null) return;
        getTutorNode(firebaseUid).child("students")
                .child(String.valueOf(studentId))
                .removeValue();
    }

    // 3. Đồng bộ / Xóa Session
    public void syncSession(String firebaseUid, Session session) {
        if (firebaseUid == null || session == null) return;
        getTutorNode(firebaseUid).child("sessions")
                .child(String.valueOf(session.getSession_id()))
                .setValue(session);
    }

    public void deleteSessionNode(String firebaseUid, int sessionId) {
        if (firebaseUid == null) return;
        getTutorNode(firebaseUid).child("sessions")
                .child(String.valueOf(sessionId))
                .removeValue();
    }

    // 4. Đồng bộ / Xóa Homework
    public void syncHomework(String firebaseUid, Homework homework) {
        if (firebaseUid == null || homework == null) return;
        getTutorNode(firebaseUid).child("homeworks")
                .child(String.valueOf(homework.getHomework_id()))
                .setValue(homework);
    }

    public void deleteHomeworkNode(String firebaseUid, int homeworkId) {
        if (firebaseUid == null) return;
        getTutorNode(firebaseUid).child("homeworks")
                .child(String.valueOf(homeworkId))
                .removeValue();
    }

    // 5. Đồng bộ Tuition
    public void syncTuition(String firebaseUid, Tuition tuition) {
        if (firebaseUid == null || tuition == null) return;
        getTutorNode(firebaseUid).child("tuitions")
                .child(String.valueOf(tuition.getTuition_id()))
                .setValue(tuition);
    }

    // 6. Đẩy toàn bộ dữ liệu từ SQLite lên Firebase
    public void pushAllToFirebase(String firebaseUid, int tutorId, SyncCallback callback) {
        if (firebaseUid == null) {
            if (callback != null) callback.onComplete(false, "Chưa xác định UID gia sư");
            return;
        }
        for (Student s : dbHelper.getStudentsByTutor(tutorId)) syncStudent(firebaseUid, s);
        for (Session ses : dbHelper.getSessionsByTutor(tutorId)) syncSession(firebaseUid, ses);
        for (Homework hw : dbHelper.getHomeworksByTutor(tutorId)) syncHomework(firebaseUid, hw);
        for (Tuition t : dbHelper.getTuitionsByTutor(tutorId)) syncTuition(firebaseUid, t);

        if (callback != null) callback.onComplete(true, "Đã đồng bộ dữ liệu lên Firebase");
    }

    // 7. Kéo toàn bộ dữ liệu từ Firebase về SQLite khi đăng nhập máy mới
    public void pullAllFromFirebase(String firebaseUid, SyncCallback callback) {
        if (firebaseUid == null) {
            if (callback != null) callback.onComplete(false, "UID không hợp lệ");
            return;
        }
        getTutorNode(firebaseUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    if (callback != null) callback.onComplete(true, "Tài khoản mới chưa có dữ liệu Cloud");
                    return;
                }

                // Khôi phục Profile Tutor
                DataSnapshot profileSnap = snapshot.child("profile");
                int tutorId = -1;
                if (profileSnap.exists()) {
                    Tutor tutor = new Tutor();
                    tutor.setFirebase_uid(firebaseUid);
                    tutor.setFullName(profileSnap.child("fullName").getValue(String.class));
                    tutor.setEmail(profileSnap.child("email").getValue(String.class));
                    tutor.setPhone(profileSnap.child("phone").getValue(String.class));
                    tutor.setSubject(profileSnap.child("subject").getValue(String.class));
                    tutorId = (int) dbHelper.insertOrUpdateTutor(tutor);
                }

                // Khôi phục Students
                for (DataSnapshot item : snapshot.child("students").getChildren()) {
                    Student s = item.getValue(Student.class);
                    if (s != null) {
                        if (tutorId > 0) s.setTutor_id(tutorId);
                        dbHelper.insertStudent(s);
                    }
                }

                // Khôi phục Sessions
                for (DataSnapshot item : snapshot.child("sessions").getChildren()) {
                    Session ses = item.getValue(Session.class);
                    if (ses != null) dbHelper.insertSession(ses);
                }

                // Khôi phục Homeworks
                for (DataSnapshot item : snapshot.child("homeworks").getChildren()) {
                    Homework hw = item.getValue(Homework.class);
                    if (hw != null) dbHelper.insertHomework(hw);
                }

                // Khôi phục Tuitions
                for (DataSnapshot item : snapshot.child("tuitions").getChildren()) {
                    Tuition t = item.getValue(Tuition.class);
                    if (t != null) dbHelper.insertOrUpdateTuition(t);
                }

                if (callback != null) callback.onComplete(true, "Khôi phục dữ liệu thành công");
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) callback.onComplete(false, error.getMessage());
            }
        });
    }
}