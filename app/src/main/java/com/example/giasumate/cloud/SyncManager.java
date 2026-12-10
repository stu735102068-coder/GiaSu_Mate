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
import java.util.List;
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
        syncTutorProfile(tutor, null);
    }

    public void syncTutorProfile(Tutor tutor, DatabaseReference.CompletionListener listener) {
        if (tutor == null || tutor.getFirebase_uid() == null) {
            if (listener != null) listener.onComplete(DatabaseError.fromException(new IllegalArgumentException("Profile invalid")), rootRef);
            return;
        }
        Map<String, Object> profileMap = new HashMap<>();
        profileMap.put("fullName", tutor.getFullName());
        profileMap.put("email", tutor.getEmail());
        profileMap.put("phone", tutor.getPhone());
        profileMap.put("subject", tutor.getSubject());
        getTutorNode(tutor.getFirebase_uid()).child("profile").setValue(profileMap, listener);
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

    // 8. Đẩy dữ liệu an toàn cho một thiết bị cá nhân (GSM-04 Stage 3)
    public void pushSingleTutorDataSafe(String firebaseUid, int tutorId, SyncCallback callback) {
        if (firebaseUid == null || tutorId <= 0) {
            if (callback != null) callback.onComplete(false, "UID hoặc thông tin gia sư không hợp lệ.");
            return;
        }

        // Bước 1: Đọc toàn bộ snapshot dưới Cloud trước để phát hiện xung đột
        getTutorNode(firebaseUid).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Tutor localTutor = dbHelper.getTutorByUid(firebaseUid);
                List<Student> localStudents = dbHelper.getStudentsByTutor(tutorId);
                List<Session> localSessions = dbHelper.getSessionsByTutor(tutorId);
                List<Homework> localHomeworks = dbHelper.getHomeworksByTutor(tutorId);
                List<Tuition> localTuitions = dbHelper.getTuitionsByTutor(tutorId);

                // 1. Kiểm tra xung đột Profile
                DataSnapshot cloudProfile = snapshot.child("profile");
                if (cloudProfile.exists() && localTutor != null) {
                    String cloudName = cloudProfile.child("fullName").getValue(String.class);
                    String cloudEmail = cloudProfile.child("email").getValue(String.class);
                    if ((cloudName != null && !cloudName.equals(localTutor.getFullName())) ||
                            (cloudEmail != null && !cloudEmail.equals(localTutor.getEmail()))) {
                        if (callback != null) callback.onComplete(false, "Phát hiện xung đột hồ sơ gia sư trên Cloud. Đã dừng đồng bộ.");
                        return;
                    }
                }

                // 2. Kiểm tra xung đột Student
                DataSnapshot cloudStudents = snapshot.child("students");
                for (DataSnapshot item : cloudStudents.getChildren()) {
                    Student cs = item.getValue(Student.class);
                    if (cs != null) {
                        for (Student ls : localStudents) {
                            if (ls.getStudent_id() == cs.getStudent_id()) {
                                if (!isEqual(ls.getFullName(), cs.getFullName()) ||
                                        !isEqual(ls.getParentPhone(), cs.getParentPhone()) ||
                                        !isEqual(ls.getGradeSubject(), cs.getGradeSubject())) {
                                    if (callback != null) callback.onComplete(false, "Phát hiện xung đột dữ liệu Học sinh trên Cloud. Đã dừng đồng bộ.");
                                    return;
                                }
                            }
                        }
                    }
                }

                // 3. Kiểm tra xung đột Session
                DataSnapshot cloudSessions = snapshot.child("sessions");
                for (DataSnapshot item : cloudSessions.getChildren()) {
                    Session cses = item.getValue(Session.class);
                    if (cses != null) {
                        for (Session lses : localSessions) {
                            if (lses.getSession_id() == cses.getSession_id()) {
                                if (!isEqual(lses.getSessionDate(), cses.getSessionDate()) ||
                                        !isEqual(lses.getStartTime(), cses.getStartTime()) ||
                                        !isEqual(lses.getStatus(), cses.getStatus())) {
                                    if (callback != null) callback.onComplete(false, "Phát hiện xung đột dữ liệu Lịch dạy trên Cloud. Đã dừng đồng bộ.");
                                    return;
                                }
                            }
                        }
                    }
                }

                // 4. Kiểm tra xung đột Homework
                DataSnapshot cloudHomeworks = snapshot.child("homeworks");
                for (DataSnapshot item : cloudHomeworks.getChildren()) {
                    Homework chw = item.getValue(Homework.class);
                    if (chw != null) {
                        for (Homework lhw : localHomeworks) {
                            if (lhw.getHomework_id() == chw.getHomework_id()) {
                                if (!isEqual(lhw.getTitle(), chw.getTitle()) ||
                                        !isEqual(lhw.getDeadline(), chw.getDeadline()) ||
                                        !isEqual(lhw.getStatus(), chw.getStatus())) {
                                    if (callback != null) callback.onComplete(false, "Phát hiện xung đột dữ liệu Bài tập trên Cloud. Đã dừng đồng bộ.");
                                    return;
                                }
                            }
                        }
                    }
                }

                // 5. Kiểm tra xung đột Tuition
                DataSnapshot cloudTuitions = snapshot.child("tuitions");
                for (DataSnapshot item : cloudTuitions.getChildren()) {
                    Tuition ct = item.getValue(Tuition.class);
                    if (ct != null) {
                        for (Tuition lt : localTuitions) {
                            if (lt.getTuition_id() == ct.getTuition_id()) {
                                if (!isEqual(lt.getMonthYear(), ct.getMonthYear()) ||
                                        lt.getIsPaid() != ct.getIsPaid() ||
                                        lt.getTotalAmount() != ct.getTotalAmount()) {
                                    if (callback != null) callback.onComplete(false, "Phát hiện xung đột dữ liệu Học phí trên Cloud. Đã dừng đồng bộ.");
                                    return;
                                }
                            }
                        }
                    }
                }

                // Bước 2: Chuẩn bị danh sách tất cả các tác vụ ghi (bao gồm Profile + Entities)
                int totalTasks = (localTutor != null ? 1 : 0) + localStudents.size() + localSessions.size() + localHomeworks.size() + localTuitions.size();

                if (totalTasks == 0) {
                    if (callback != null) callback.onComplete(true, "Không có dữ liệu mới cần đồng bộ.");
                    return;
                }

                final int[] completedCounter = {0};
                final boolean[] hasFailed = {false};

                DatabaseReference.CompletionListener completionListener = (error, ref) -> {
                    if (hasFailed[0]) return;

                    if (error != null) {
                        hasFailed[0] = true;
                        if (callback != null) callback.onComplete(false, "Đồng bộ không hoàn tất: " + error.getMessage());
                        return;
                    }

                    completedCounter[0]++;
                    if (completedCounter[0] >= totalTasks) {
                        if (callback != null) callback.onComplete(true, "Sao lưu dữ liệu lên Firebase thành công!");
                    }
                };

                // Thực hiện ghi từng node kèm CompletionListener (kể cả Profile)
                if (localTutor != null) {
                    syncTutorProfile(localTutor, completionListener);
                }
                for (Student s : localStudents) {
                    getTutorNode(firebaseUid).child("students").child(String.valueOf(s.getStudent_id())).setValue(s, completionListener);
                }
                for (Session ses : localSessions) {
                    getTutorNode(firebaseUid).child("sessions").child(String.valueOf(ses.getSession_id())).setValue(ses, completionListener);
                }
                for (Homework hw : localHomeworks) {
                    getTutorNode(firebaseUid).child("homeworks").child(String.valueOf(hw.getHomework_id())).setValue(hw, completionListener);
                }
                for (Tuition t : localTuitions) {
                    getTutorNode(firebaseUid).child("tuitions").child(String.valueOf(t.getTuition_id())).setValue(t, completionListener);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) callback.onComplete(false, "Lỗi kết nối Firebase: " + error.getMessage());
            }
        });
    }

    private boolean isEqual(String s1, String s2) {
        if (s1 == null && s2 == null) return true;
        if (s1 == null || s2 == null) return false;
        return s1.equals(s2);
    }
}