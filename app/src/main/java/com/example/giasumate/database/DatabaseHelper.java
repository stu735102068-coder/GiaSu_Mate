package com.example.giasumate.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.giasumate.model.Homework;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "giasumate.db";
    public static final int DATABASE_VERSION = 2;

    // Tên 5 bảng chuẩn hóa (Báo cáo Mục 4.3)
    public static final String TABLE_TUTOR = "Tutor";
    public static final String TABLE_STUDENT = "Student";
    public static final String TABLE_SESSION = "Session";
    public static final String TABLE_HOMEWORK = "Homework";
    public static final String TABLE_TUITION = "Tuition";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Bật ràng buộc khóa ngoại ON DELETE CASCADE
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Bảng Tutor
        db.execSQL("CREATE TABLE " + TABLE_TUTOR + " (" +
                "tutor_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "firebase_uid TEXT NOT NULL UNIQUE, " +
                "full_name TEXT NOT NULL, " +
                "email TEXT NOT NULL UNIQUE, " +
                "phone TEXT, " +
                "subject TEXT)");

        // 2. Bảng Student
        db.execSQL("CREATE TABLE " + TABLE_STUDENT + " (" +
                "student_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "tutor_id INTEGER NOT NULL, " +
                "full_name TEXT NOT NULL, " +
                "grade_subject TEXT NOT NULL, " +
                "parent_name TEXT, " +
                "parent_phone TEXT NOT NULL, " +
                "parent_email TEXT, " +
                "address TEXT, " +
                "fee_per_session REAL NOT NULL DEFAULT 0, " +
                "avatar_uri TEXT, " +
                "status TEXT DEFAULT 'Đang học', " +
                "note TEXT, " +
                "FOREIGN KEY(tutor_id) REFERENCES " + TABLE_TUTOR + "(tutor_id) ON DELETE CASCADE)");

        // 3. Bảng Session
        db.execSQL("CREATE TABLE " + TABLE_SESSION + " (" +
                "session_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "student_id INTEGER NOT NULL, " +
                "session_date TEXT NOT NULL, " +
                "start_time TEXT NOT NULL, " +
                "end_time TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "lesson_content TEXT, " +
                "feedback TEXT, " +
                "FOREIGN KEY(student_id) REFERENCES " + TABLE_STUDENT + "(student_id) ON DELETE CASCADE)");

        // 4. Bảng Homework
        db.execSQL("CREATE TABLE " + TABLE_HOMEWORK + " (" +
                "homework_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "student_id INTEGER NOT NULL, " +
                "title TEXT NOT NULL, " +
                "description TEXT, " +
                "deadline TEXT NOT NULL, " +
                "status TEXT NOT NULL, " +
                "score REAL, " +
                "image_uri TEXT, " +
                "feedback TEXT, " +
                "reference_link TEXT, " +
                "assignment_key TEXT, " +
                "attachment_uri TEXT, " +
                "submitted_at TEXT, " +
                "FOREIGN KEY(student_id) REFERENCES " + TABLE_STUDENT + "(student_id) ON DELETE CASCADE)");

        // 5. Bảng Tuition
        db.execSQL("CREATE TABLE " + TABLE_TUITION + " (" +
                "tuition_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "student_id INTEGER NOT NULL, " +
                "month_year TEXT NOT NULL, " +
                "total_sessions INTEGER NOT NULL DEFAULT 0, " +
                "total_amount REAL NOT NULL DEFAULT 0, " +
                "is_paid INTEGER NOT NULL DEFAULT 0, " +
                "paid_date TEXT, " +
                "FOREIGN KEY(student_id) REFERENCES " + TABLE_STUDENT + "(student_id) ON DELETE CASCADE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1 && newVersion >= 2) {
            db.execSQL("ALTER TABLE " + TABLE_HOMEWORK + " ADD COLUMN feedback TEXT");
            db.execSQL("ALTER TABLE " + TABLE_HOMEWORK + " ADD COLUMN reference_link TEXT");
            db.execSQL("ALTER TABLE " + TABLE_HOMEWORK + " ADD COLUMN assignment_key TEXT");
            db.execSQL("ALTER TABLE " + TABLE_HOMEWORK + " ADD COLUMN attachment_uri TEXT");
            db.execSQL("ALTER TABLE " + TABLE_HOMEWORK + " ADD COLUMN submitted_at TEXT");
            db.execSQL("UPDATE " + TABLE_HOMEWORK + " SET assignment_key = 'hw-' || homework_id");
            return;
        }
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TUITION);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HOMEWORK);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSION);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STUDENT);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TUTOR);
        onCreate(db);
    }

    // ==================== DAO 1: TUTOR ====================
    public long insertOrUpdateTutor(Tutor tutor) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("firebase_uid", tutor.getFirebase_uid());
        values.put("full_name", tutor.getFullName());
        values.put("email", tutor.getEmail());
        values.put("phone", tutor.getPhone());
        values.put("subject", tutor.getSubject());

        Tutor existingByUid = getTutorByUid(tutor.getFirebase_uid());
        if (existingByUid != null) {
            db.update(TABLE_TUTOR, values, "firebase_uid = ?", new String[]{tutor.getFirebase_uid()});
            return existingByUid.getTutor_id();
        }

        // Kiểm tra nếu email đã tồn tại với UID khác (tránh vi phạm UNIQUE constraint)
        Tutor existingByEmail = getTutorByEmail(tutor.getEmail());
        if (existingByEmail != null && existingByEmail.getFirebase_uid() != null
                && !existingByEmail.getFirebase_uid().equals(tutor.getFirebase_uid())) {
            return -1;
        }

        return db.insert(TABLE_TUTOR, null, values);
    }

    public Tutor getTutorByUid(String firebaseUid) {
        if (firebaseUid == null) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TUTOR + " WHERE firebase_uid = ?", new String[]{firebaseUid});
        Tutor tutor = null;
        if (cursor.moveToFirst()) {
            tutor = new Tutor(
                    cursor.getInt(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getString(4), cursor.getString(5)
            );
        }
        cursor.close();
        return tutor;
    }

    public Tutor getTutorByEmail(String email) {
        if (email == null) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_TUTOR + " WHERE email = ?", new String[]{email});
        Tutor tutor = null;
        if (cursor.moveToFirst()) {
            tutor = new Tutor(
                    cursor.getInt(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getString(4), cursor.getString(5)
            );
        }
        cursor.close();
        return tutor;
    }

    // ==================== DAO 2: STUDENT ====================
    public long insertStudent(Student s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (s.getStudent_id() > 0) values.put("student_id", s.getStudent_id());
        values.put("tutor_id", s.getTutor_id());
        values.put("full_name", s.getFullName());
        values.put("grade_subject", s.getGradeSubject());
        values.put("parent_name", s.getParentName());
        values.put("parent_phone", s.getParentPhone());
        values.put("parent_email", s.getParentEmail());
        values.put("address", s.getAddress());
        values.put("fee_per_session", s.getFeePerSession());
        values.put("avatar_uri", s.getAvatarUri());
        values.put("status", s.getStatus() != null ? s.getStatus() : "Đang học");
        values.put("note", s.getNote());
        return db.insertWithOnConflict(TABLE_STUDENT, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int updateStudent(Student s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("full_name", s.getFullName());
        values.put("grade_subject", s.getGradeSubject());
        values.put("parent_name", s.getParentName());
        values.put("parent_phone", s.getParentPhone());
        values.put("parent_email", s.getParentEmail());
        values.put("address", s.getAddress());
        values.put("fee_per_session", s.getFeePerSession());
        values.put("avatar_uri", s.getAvatarUri());
        values.put("status", s.getStatus());
        values.put("note", s.getNote());
        return db.update(TABLE_STUDENT, values, "student_id = ?", new String[]{String.valueOf(s.getStudent_id())});
    }

    public int deleteStudent(int studentId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_STUDENT, "student_id = ?", new String[]{String.valueOf(studentId)});
    }

    public List<Student> getStudentsByTutor(int tutorId) {
        List<Student> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_STUDENT + " WHERE tutor_id = ? ORDER BY student_id DESC",
                new String[]{String.valueOf(tutorId)});
        while (c.moveToNext()) {
            list.add(new Student(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getString(6), c.getString(7),
                    c.getDouble(8), c.getString(9), c.getString(10), c.getString(11)
            ));
        }
        c.close();
        return list;
    }

    public Student getStudentById(int studentId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_STUDENT + " WHERE student_id = ?",
                new String[]{String.valueOf(studentId)});
        Student s = null;
        if (c.moveToFirst()) {
            s = new Student(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getString(6), c.getString(7),
                    c.getDouble(8), c.getString(9), c.getString(10), c.getString(11)
            );
        }
        c.close();
        return s;
    }

    // ==================== DAO 3: SESSION ====================
    public long insertSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (session.getSession_id() > 0) values.put("session_id", session.getSession_id());
        values.put("student_id", session.getStudentId());
        values.put("session_date", session.getSessionDate());
        values.put("start_time", session.getStartTime());
        values.put("end_time", session.getEndTime());
        values.put("status", session.getStatus());
        values.put("lesson_content", session.getLessonContent());
        values.put("feedback", session.getFeedback());
        return db.insertWithOnConflict(TABLE_SESSION, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int updateSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("student_id", session.getStudentId());
        values.put("session_date", session.getSessionDate());
        values.put("start_time", session.getStartTime());
        values.put("end_time", session.getEndTime());
        values.put("status", session.getStatus());
        values.put("lesson_content", session.getLessonContent());
        values.put("feedback", session.getFeedback());
        return db.update(TABLE_SESSION, values, "session_id = ?", new String[]{String.valueOf(session.getSession_id())});
    }

    public int deleteSession(int sessionId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_SESSION, "session_id = ?", new String[]{String.valueOf(sessionId)});
    }

    public List<Session> getSessionsByTutor(int tutorId) {
        List<Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT s.* FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT +
                " st ON s.student_id = st.student_id WHERE st.tutor_id = ? ORDER BY s.session_date DESC, s.start_time ASC";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});
        while (c.moveToNext()) {
            list.add(new Session(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getString(6), c.getString(7)
            ));
        }
        c.close();
        return list;
    }

    public boolean isTimeConflict(int tutorId, String date, String startTime, String endTime, int excludeSessionId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT +
                " st ON s.student_id = st.student_id WHERE st.tutor_id = ? AND s.session_date = ? " +
                "AND s.session_id != ? AND (? < s.end_time AND ? > s.start_time)";
        Cursor c = db.rawQuery(query, new String[]{
                String.valueOf(tutorId), date, String.valueOf(excludeSessionId), startTime, endTime
        });
        boolean conflict = false;
        if (c.moveToFirst()) conflict = c.getInt(0) > 0;
        c.close();
        return conflict;
    }

    // ==================== DAO 4: HOMEWORK ====================
    public long insertHomework(Homework hw) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (hw.getHomework_id() > 0) values.put("homework_id", hw.getHomework_id());
        values.put("student_id", hw.getStudentId());
        values.put("title", hw.getTitle());
        values.put("description", hw.getDescription());
        values.put("deadline", hw.getDeadline());
        values.put("status", hw.getStatus());
        values.put("score", hw.getScore());
        values.put("image_uri", hw.getImageUri());
        values.put("feedback", hw.getFeedback());
        values.put("reference_link", hw.getReferenceLink());
        values.put("assignment_key", hw.getAssignmentKey());
        values.put("attachment_uri", hw.getAttachmentUri());
        values.put("submitted_at", hw.getSubmittedAt());
        return db.insertWithOnConflict(TABLE_HOMEWORK, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int updateHomework(Homework hw) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("student_id", hw.getStudentId());
        values.put("title", hw.getTitle());
        values.put("description", hw.getDescription());
        values.put("deadline", hw.getDeadline());
        values.put("status", hw.getStatus());
        values.put("score", hw.getScore());
        values.put("image_uri", hw.getImageUri());
        values.put("feedback", hw.getFeedback());
        values.put("reference_link", hw.getReferenceLink());
        values.put("assignment_key", hw.getAssignmentKey());
        values.put("attachment_uri", hw.getAttachmentUri());
        values.put("submitted_at", hw.getSubmittedAt());
        return db.update(TABLE_HOMEWORK, values, "homework_id = ?", new String[]{String.valueOf(hw.getHomework_id())});
    }

    public Homework getHomeworkById(int homeworkId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLE_HOMEWORK + " WHERE homework_id = ?",
                new String[]{String.valueOf(homeworkId)});
        Homework hw = null;
        if (c.moveToFirst()) hw = readHomework(c);
        c.close();
        return hw;
    }

    public List<Homework> getHomeworksByAssignment(int tutorId, String assignmentKey) {
        List<Homework> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT h.* FROM " + TABLE_HOMEWORK + " h INNER JOIN " + TABLE_STUDENT +
                " st ON h.student_id = st.student_id WHERE st.tutor_id = ? " +
                "AND COALESCE(h.assignment_key, 'hw-' || h.homework_id) = ? " +
                "ORDER BY CASE h.status WHEN 'Đã chấm' THEN 0 WHEN 'Chờ chấm' THEN 1 ELSE 2 END, st.full_name ASC";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId), assignmentKey});
        while (c.moveToNext()) {
            list.add(readHomework(c));
        }
        c.close();
        return list;
    }

    private Homework readHomework(Cursor c) {
        Homework hw = new Homework(
                c.getInt(c.getColumnIndexOrThrow("homework_id")),
                c.getInt(c.getColumnIndexOrThrow("student_id")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("description")),
                c.getString(c.getColumnIndexOrThrow("deadline")),
                c.getString(c.getColumnIndexOrThrow("status")),
                c.getDouble(c.getColumnIndexOrThrow("score")),
                c.getString(c.getColumnIndexOrThrow("image_uri"))
        );
        hw.setFeedback(c.getString(c.getColumnIndexOrThrow("feedback")));
        hw.setReferenceLink(c.getString(c.getColumnIndexOrThrow("reference_link")));
        hw.setAssignmentKey(c.getString(c.getColumnIndexOrThrow("assignment_key")));
        hw.setAttachmentUri(c.getString(c.getColumnIndexOrThrow("attachment_uri")));
        hw.setSubmittedAt(c.getString(c.getColumnIndexOrThrow("submitted_at")));
        return hw;
    }

    public int deleteHomework(int homeworkId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_HOMEWORK, "homework_id = ?", new String[]{String.valueOf(homeworkId)});
    }

    public List<Homework> getHomeworksByTutor(int tutorId) {
        List<Homework> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT h.* FROM " + TABLE_HOMEWORK + " h INNER JOIN " + TABLE_STUDENT +
                " st ON h.student_id = st.student_id WHERE st.tutor_id = ? ORDER BY h.deadline ASC";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});
        while (c.moveToNext()) {
            list.add(readHomework(c));
        }
        c.close();
        return list;
    }

    // ==================== DAO 5: TUITION ====================
    public long insertOrUpdateTuition(Tuition t) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (t.getTuition_id() > 0) values.put("tuition_id", t.getTuition_id());
        values.put("student_id", t.getStudentId());
        values.put("month_year", t.getMonthYear());
        values.put("total_sessions", t.getTotalSessions());
        values.put("total_amount", t.getTotalAmount());
        values.put("is_paid", t.getIsPaid());
        values.put("paid_date", t.getPaidDate());
        return db.insertWithOnConflict(TABLE_TUITION, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<Tuition> getTuitionsByTutor(int tutorId) {
        List<Tuition> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT t.* FROM " + TABLE_TUITION + " t INNER JOIN " + TABLE_STUDENT +
                " st ON t.student_id = st.student_id WHERE st.tutor_id = ? ORDER BY t.month_year DESC";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});
        while (c.moveToNext()) {
            list.add(new Tuition(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getInt(3),
                    c.getDouble(4), c.getInt(5), c.getString(6)
            ));
        }
        c.close();
        return list;
    }

    public int countTaughtSessionsInMonth(int studentId, String monthYear) {
        // monthYear dạng "MM/YYYY" -> chuyển thành "YYYY-MM" để khớp session_date "YYYY-MM-DD"
        String[] parts = monthYear.split("/");
        if (parts.length != 2) return 0;
        String prefix = parts[1] + "-" + parts[0];
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SESSION +
                        " WHERE student_id = ? AND status = 'Đã dạy' AND session_date LIKE ?",
                new String[]{String.valueOf(studentId), prefix + "%"});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    // ==================== DAO 6: DASHBOARD STATS (GSM-04) ====================

    // 1. Số học sinh đang học theo tutor_id
    public int getActiveStudentCount(int tutorId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_STUDENT + " WHERE tutor_id = ? AND status = 'Đang học'",
                new String[]{String.valueOf(tutorId)});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    // 2. Số buổi dạy trong tuần hiện tại (từ thứ Hai đến Chủ nhật)
    public int getSessionsInWeekCount(int tutorId, String startDate, String endDate) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT +
                " st ON s.student_id = st.student_id WHERE st.tutor_id = ? AND s.session_date >= ? AND s.session_date <= ?";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId), startDate, endDate});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    // 3. Số bài tập chờ chấm theo tutor_id
    public int getHomeworkToGradeCount(int tutorId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT COUNT(*) FROM " + TABLE_HOMEWORK + " h INNER JOIN " + TABLE_STUDENT +
                " st ON h.student_id = st.student_id WHERE st.tutor_id = ? AND h.status = 'Chờ chấm'";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    // 4. Tổng học phí chưa thu (is_paid = 0) theo tutor_id
    public double getUnpaidTuitionTotal(int tutorId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT SUM(t.total_amount) FROM " + TABLE_TUITION + " t INNER JOIN " + TABLE_STUDENT +
                " st ON t.student_id = st.student_id WHERE st.tutor_id = ? AND t.is_paid = 0";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});
        double total = 0.0;
        if (c.moveToFirst()) total = c.getDouble(0);
        c.close();
        return total;
    }

    // 5. Thông tin buổi dạy sắp tới nhất của gia sư (chưa kết thúc)
    public String[] getUpcomingSessionInfo(int tutorId, String todayDate, String currentTime) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT st.full_name, st.grade_subject, s.session_date, s.start_time, s.end_time " +
                "FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT + " st ON s.student_id = st.student_id " +
                "WHERE st.tutor_id = ? AND s.status != 'Đã dạy' " +
                "AND (s.session_date > ? OR (s.session_date = ? AND s.end_time > ?)) " +
                "ORDER BY s.session_date ASC, s.start_time ASC LIMIT 1";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId), todayDate, todayDate, currentTime});
        String[] res = null;
        if (c.moveToFirst()) {
            res = new String[]{
                    c.getString(0), // full_name
                    c.getString(1), // grade_subject
                    c.getString(2), // session_date
                    c.getString(3), // start_time
                    c.getString(4)  // end_time
            };
        }
        c.close();
        return res;
    }

    public String[] getUpcomingSessionInfo(int tutorId, String todayDate) {
        return getUpcomingSessionInfo(tutorId, todayDate, "00:00");
    }

    // 6. Danh sách công việc hôm nay (buổi dạy hôm nay + bài tập chờ chấm / bài tập đến hạn chưa nộp)
    public List<String> getTodayTaskList(int tutorId, String todayDate) {
        List<String> tasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        // 1. Buổi dạy hôm nay
        String sessionQuery = "SELECT st.full_name, st.grade_subject, s.start_time, s.end_time " +
                "FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT + " st ON s.student_id = st.student_id " +
                "WHERE st.tutor_id = ? AND s.session_date = ? " +
                "ORDER BY s.start_time ASC";
        Cursor cs = db.rawQuery(sessionQuery, new String[]{String.valueOf(tutorId), todayDate});
        while (cs.moveToNext()) {
            String name = cs.getString(0);
            String subject = cs.getString(1);
            String start = cs.getString(2);
            String end = cs.getString(3);
            tasks.add("Dạy lớp " + subject + " - " + name + " (" + start + " - " + end + ")");
        }
        cs.close();

        // 2. Bài tập chờ chấm hoặc hạn hôm nay (Phân biệt Chấm bài vs Hạn nộp bài)
        String hwQuery = "SELECT h.title, st.full_name, h.status FROM " + TABLE_HOMEWORK + " h INNER JOIN " + TABLE_STUDENT +
                " st ON h.student_id = st.student_id WHERE st.tutor_id = ? AND (h.status = 'Chờ chấm' OR (h.status = 'Chưa nộp' AND h.deadline = ?))";
        Cursor ch = db.rawQuery(hwQuery, new String[]{String.valueOf(tutorId), todayDate});
        while (ch.moveToNext()) {
            String title = ch.getString(0);
            String name = ch.getString(1);
            String status = ch.getString(2);
            if ("Chờ chấm".equals(status)) {
                tasks.add("Chấm bài: " + title + " của " + name);
            } else {
                tasks.add("Hạn nộp bài: " + title + " của " + name);
            }
        }
        ch.close();

        return tasks;
    }
    public Tuition getTuitionByStudentAndMonth(int studentId, String monthYear) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_TUITION + " WHERE student_id = ? AND month_year = ? LIMIT 1",
                new String[]{String.valueOf(studentId), monthYear}
        );
        Tuition t = null;
        if (c.moveToFirst()) {
            t = new Tuition(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getInt(3),
                    c.getDouble(4), c.getInt(5), c.getString(6)
            );
        }
        c.close();
        return t;
    }

    public List<Session> getTaughtSessionsInMonth(int studentId, String monthYear) {
        List<Session> list = new ArrayList<>();
        String[] parts = monthYear.split("/");
        if (parts.length != 2) return list;
        String prefix = parts[1] + "-" + parts[0]; // YYYY-MM

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_SESSION +
                        " WHERE student_id = ? AND status = 'Đã dạy' AND session_date LIKE ? " +
                        "ORDER BY session_date ASC, start_time ASC",
                new String[]{String.valueOf(studentId), prefix + "%"}
        );
        while (c.moveToNext()) {
            list.add(new Session(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getString(6), c.getString(7)
            ));
        }
        c.close();
        return list;
    }
}