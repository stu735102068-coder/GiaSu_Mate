package com.example.giasumate.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.giasumate.model.Homework;
import com.example.giasumate.model.Session;
import com.example.giasumate.model.Student;
import com.example.giasumate.model.Tuition;
import com.example.giasumate.model.Tutor;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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
        if (oldVersion < 2) {
            addColumnIfNotExists(db, TABLE_HOMEWORK, "feedback", "TEXT");
            addColumnIfNotExists(db, TABLE_HOMEWORK, "reference_link", "TEXT");
            addColumnIfNotExists(db, TABLE_HOMEWORK, "assignment_key", "TEXT");
            addColumnIfNotExists(db, TABLE_HOMEWORK, "attachment_uri", "TEXT");
            addColumnIfNotExists(db, TABLE_HOMEWORK, "submitted_at", "TEXT");
            try {
                db.execSQL("UPDATE " + TABLE_HOMEWORK + " SET assignment_key = 'hw-' || homework_id WHERE assignment_key IS NULL");
            } catch (Exception ignored) {}
        }
    }

    private void addColumnIfNotExists(SQLiteDatabase db, String tableName, String columnName, String columnType) {
        try {
            db.execSQL("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + columnType);
        } catch (Exception ignored) {
            // Cột đã tồn tại, không ném ngoại lệ
        }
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

    // --- HÀM BỔ SUNG CHO MODULE LỊCH DẠY CỦA TÙNG (com.example.giasumate.Session) ---

    public List<com.example.giasumate.Session> getSessionsByDateAndStatus(int tutorId, String dateStr, String currentFilter) {
        List<com.example.giasumate.Session> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String dbDate = convertToDbDate(dateStr);

        StringBuilder query = new StringBuilder();
        query.append("SELECT s.session_id, st.grade_subject, st.full_name, st.address, s.session_date, s.start_time, s.end_time, s.status, s.lesson_content, s.feedback ");
        query.append("FROM ").append(TABLE_SESSION).append(" s INNER JOIN ").append(TABLE_STUDENT).append(" st ON s.student_id = st.student_id ");
        query.append("WHERE st.tutor_id = ? AND (s.session_date = ? OR s.session_date = ?) ");

        List<String> args = new ArrayList<>();
        args.add(String.valueOf(tutorId));
        args.add(dateStr);
        args.add(dbDate);

        if (currentFilter != null && !"Tất cả".equalsIgnoreCase(currentFilter.trim())) {
            query.append("AND s.status = ? ");
            args.add(currentFilter.trim());
        }

        query.append("ORDER BY s.start_time ASC");

        Cursor c = db.rawQuery(query.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            list.add(new com.example.giasumate.Session(
                    c.getInt(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3),
                    formatDisplayDate(c.getString(4)),
                    c.getString(5),
                    c.getString(6),
                    c.getString(7),
                    c.getString(8),
                    c.getString(9)
            ));
        }
        c.close();
        return list;
    }

    public List<com.example.giasumate.Session> getSessionsByDateAndStatus(String dateStr, String currentFilter) {
        return getSessionsByDateAndStatus(1, dateStr, currentFilter);
    }

    public List<com.example.giasumate.Session> getSessionsByDate(String dateStr) {
        return getSessionsByDateAndStatus(1, dateStr, "Tất cả");
    }

    public List<com.example.giasumate.Session> getSessionsByDate(int tutorId, String dateStr) {
        return getSessionsByDateAndStatus(tutorId, dateStr, "Tất cả");
    }

    public boolean hasScheduleConflict(int tutorId, String dateStr, String startTime, String endTime, int excludeSessionId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String dbDate = convertToDbDate(dateStr);
        String query = "SELECT COUNT(*) FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT +
                " st ON s.student_id = st.student_id WHERE st.tutor_id = ? AND (s.session_date = ? OR s.session_date = ?) " +
                "AND s.session_id != ? AND (? < s.end_time AND ? > s.start_time)";
        Cursor c = db.rawQuery(query, new String[]{
                String.valueOf(tutorId), dateStr, dbDate, String.valueOf(excludeSessionId), startTime, endTime
        });
        boolean conflict = false;
        if (c.moveToFirst()) conflict = c.getInt(0) > 0;
        c.close();
        return conflict;
    }

    public boolean hasScheduleConflict(String dateStr, String startTime, String endTime, int excludeSessionId) {
        return hasScheduleConflict(1, dateStr, startTime, endTime, excludeSessionId);
    }

    public long addSession(com.example.giasumate.Session s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        int studentId = s.getStudentId();
        if (studentId <= 0 && s.getStudentName() != null) {
            studentId = findStudentIdByName(s.getStudentName());
        }

        Student student = getStudentById(studentId);
        if (student == null) {
            Log.e("DatabaseHelper", "addSession error: student_id " + studentId + " does not exist in Student table");
            return -1;
        }

        values.put("student_id", student.getStudent_id());
        values.put("session_date", convertToDbDate(s.getDate()));
        values.put("start_time", s.getStartTime());
        values.put("end_time", s.getEndTime());
        values.put("status", s.getStatus() != null ? s.getStatus() : "Sắp tới");
        values.put("lesson_content", s.getLessonContent());
        values.put("feedback", s.getFeedback());

        long rowId = db.insert(TABLE_SESSION, null, values);
        if (rowId > 0 && "Đã dạy".equalsIgnoreCase(s.getStatus())) {
            autoUpdateTuitionForSession((int) rowId);
        }
        return rowId;
    }

    public int updateSession(com.example.giasumate.Session s) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        int studentId = s.getStudentId();
        if (studentId <= 0 && s.getStudentName() != null) {
            studentId = findStudentIdByName(s.getStudentName());
        }

        Student student = getStudentById(studentId);
        if (student != null) {
            values.put("student_id", student.getStudent_id());
        }

        values.put("session_date", convertToDbDate(s.getDate()));
        values.put("start_time", s.getStartTime());
        values.put("end_time", s.getEndTime());
        values.put("status", s.getStatus());
        values.put("lesson_content", s.getLessonContent());
        values.put("feedback", s.getFeedback());

        int rows = db.update(TABLE_SESSION, values, "session_id = ?", new String[]{String.valueOf(s.getId())});
        if (rows > 0) {
            autoUpdateTuitionForSession(s.getId());
        }
        return rows;
    }

    public int updateSessionAttendance(int sessionId, String status, String lessonContent, String feedback) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("status", status);
        values.put("lesson_content", lessonContent);
        values.put("feedback", feedback);
        int rows = db.update(TABLE_SESSION, values, "session_id = ?", new String[]{String.valueOf(sessionId)});
        if (rows > 0) {
            autoUpdateTuitionForSession(sessionId);
        }
        return rows;
    }

    public void autoUpdateTuitionForSession(int sessionId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT student_id, session_date FROM " + TABLE_SESSION + " WHERE session_id = ?",
                new String[]{String.valueOf(sessionId)});
        if (c != null && c.moveToFirst()) {
            int studentId = c.getInt(0);
            String dateStr = c.getString(1);
            c.close();

            String monthYear = formatMonthYearFromDate(dateStr);
            if (monthYear != null && !monthYear.isEmpty()) {
                recalculateAndSaveTuition(studentId, monthYear);
            }
        }
    }

    public void recalculateAndSaveTuition(int studentId, String monthYear) {
        Student student = getStudentById(studentId);
        if (student == null) return;

        int sessionCount = countTaughtSessionsInMonth(studentId, monthYear);
        double totalAmount = sessionCount * student.getFeePerSession();

        Tuition existing = getTuitionByStudentAndMonth(studentId, monthYear);
        if (existing != null) {
            existing.setTotalSessions(sessionCount);
            existing.setTotalAmount(totalAmount);
            insertOrUpdateTuition(existing);
        } else if (sessionCount > 0 && totalAmount > 0) {
            Tuition newTuition = new Tuition(0, studentId, monthYear, sessionCount, totalAmount, 0, null);
            insertOrUpdateTuition(newTuition);
        }
    }

    private String formatMonthYearFromDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            if (dateStr.contains("/")) {
                String[] parts = dateStr.split("/");
                if (parts.length == 3) {
                    return parts[1] + "/" + parts[2];
                }
            } else if (dateStr.contains("-")) {
                String[] parts = dateStr.split("-");
                if (parts.length == 3) {
                    return parts[1] + "/" + parts[0];
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public com.example.giasumate.Session getSessionById(int sessionId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT s.session_id, st.grade_subject, st.full_name, st.address, s.session_date, s.start_time, s.end_time, s.status, s.lesson_content, s.feedback " +
                "FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT + " st ON s.student_id = st.student_id " +
                "WHERE s.session_id = ?";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(sessionId)});
        com.example.giasumate.Session session = null;
        if (c.moveToFirst()) {
            session = new com.example.giasumate.Session(
                    c.getInt(0),
                    c.getString(1),
                    c.getString(2),
                    c.getString(3),
                    formatDisplayDate(c.getString(4)),
                    c.getString(5),
                    c.getString(6),
                    c.getString(7),
                    c.getString(8),
                    c.getString(9)
            );
        }
        c.close();
        return session;
    }

    private int findStudentIdByName(String name) {
        if (name == null || name.trim().isEmpty()) return -1;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT student_id FROM " + TABLE_STUDENT + " WHERE full_name = ? LIMIT 1", new String[]{name.trim()});
        int id = -1;
        if (c.moveToFirst()) {
            id = c.getInt(0);
        }
        c.close();
        return id;
    }

    private String convertToDbDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) return "";
        String trimmed = dateStr.trim();
        String[] parts = trimmed.split("/");
        if (parts.length == 3) { // dd/MM/yyyy -> yyyy-MM-dd
            return parts[2] + "-" + parts[1] + "-" + parts[0];
        }
        return trimmed;
    }

    private String formatDisplayDate(String dbDate) {
        if (dbDate == null || dbDate.trim().isEmpty()) return "";
        String trimmed = dbDate.trim();
        String[] parts = trimmed.split("-");
        if (parts.length == 3) { // yyyy-MM-dd -> dd/MM/yyyy
            return parts[2] + "/" + parts[1] + "/" + parts[0];
        }
        return trimmed;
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
        String altPrefix = parts[0] + "/" + parts[1]; // MM/YYYY
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_SESSION +
                        " WHERE student_id = ? AND status = 'Đã dạy' AND (session_date LIKE ? OR session_date LIKE ?)",
                new String[]{String.valueOf(studentId), prefix + "%", "%" + altPrefix});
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
    public String[] getUpcomingSessionInfo(int tutorId, String todayIso, String todayDisplay, String currentTime) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT st.full_name, st.grade_subject, s.session_date, s.start_time, s.end_time, s.status " +
                "FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT + " st ON s.student_id = st.student_id " +
                "WHERE st.tutor_id = ? AND s.status != 'Đã dạy' AND s.status != 'Đã hủy'";
        Cursor c = db.rawQuery(query, new String[]{String.valueOf(tutorId)});

        String[] nearestSession = null;
        long minTimeDiff = Long.MAX_VALUE;
        long nowMillis = System.currentTimeMillis();

        SimpleDateFormat sdfFull = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        SimpleDateFormat sdfDisplayFull = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

        while (c != null && c.moveToNext()) {
            String name = c.getString(0);
            String subject = c.getString(1);
            String dateStr = c.getString(2);
            String start = c.getString(3);
            String end = c.getString(4);

            long endMillis = 0;
            long startMillis = 0;
            try {
                if (dateStr.contains("-")) {
                    Date endDate = sdfFull.parse(dateStr + " " + end);
                    Date startDate = sdfFull.parse(dateStr + " " + start);
                    if (endDate != null) endMillis = endDate.getTime();
                    if (startDate != null) startMillis = startDate.getTime();
                } else if (dateStr.contains("/")) {
                    Date endDate = sdfDisplayFull.parse(dateStr + " " + end);
                    Date startDate = sdfDisplayFull.parse(dateStr + " " + start);
                    if (endDate != null) endMillis = endDate.getTime();
                    if (startDate != null) startMillis = startDate.getTime();
                }
            } catch (Exception ignored) {}

            if (endMillis > 0 && endMillis >= nowMillis) {
                long diff = startMillis - nowMillis;
                if (diff < minTimeDiff) {
                    minTimeDiff = diff;
                    boolean isToday = dateStr.equals(todayIso) || dateStr.equals(todayDisplay)
                            || (diff >= -7200000 && diff <= 43200000 && isSameDayMillis(startMillis, nowMillis));
                    nearestSession = new String[]{
                            name,
                            subject,
                            dateStr,
                            start,
                            end,
                            isToday ? "HÔM NAY" : "SẮP TỚI"
                    };
                }
            }
        }
        if (c != null) c.close();
        return nearestSession;
    }

    private boolean isSameDayMillis(long t1, long t2) {
        Calendar c1 = Calendar.getInstance();
        c1.setTimeInMillis(t1);
        Calendar c2 = Calendar.getInstance();
        c2.setTimeInMillis(t2);
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
               c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    public String[] getUpcomingSessionInfo(int tutorId, String todayDate) {
        return getUpcomingSessionInfo(tutorId, todayDate, todayDate, "00:00");
    }

    // 6. Danh sách công việc hôm nay (buổi dạy chưa dạy hôm nay + bài tập chờ chấm + học phí chưa thu)
    public List<String> getTodayTaskList(int tutorId, String todayIso, String todayDisplay) {
        List<String> tasks = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        // 1. Buổi dạy hôm nay chưa hoàn thành (status != 'Đã dạy' và != 'Đã hủy')
        String sessionQuery = "SELECT st.full_name, st.grade_subject, s.start_time, s.end_time " +
                "FROM " + TABLE_SESSION + " s INNER JOIN " + TABLE_STUDENT + " st ON s.student_id = st.student_id " +
                "WHERE st.tutor_id = ? AND (s.session_date = ? OR s.session_date = ?) AND s.status != 'Đã dạy' AND s.status != 'Đã hủy' " +
                "ORDER BY s.start_time ASC";
        Cursor cs = db.rawQuery(sessionQuery, new String[]{String.valueOf(tutorId), todayIso, todayDisplay});
        while (cs != null && cs.moveToNext()) {
            String name = cs.getString(0);
            String subject = cs.getString(1);
            String start = cs.getString(2);
            String end = cs.getString(3);
            tasks.add("Dạy lớp " + subject + " - " + name + " (" + start + " - " + end + ")");
        }
        if (cs != null) cs.close();

        // 2. Bài tập đang chờ chấm
        String hwQuery = "SELECT h.title, st.full_name FROM " + TABLE_HOMEWORK + " h INNER JOIN " + TABLE_STUDENT +
                " st ON h.student_id = st.student_id WHERE st.tutor_id = ? AND h.status = 'Chờ chấm'";
        Cursor ch = db.rawQuery(hwQuery, new String[]{String.valueOf(tutorId)});
        while (ch != null && ch.moveToNext()) {
            String title = ch.getString(0);
            String name = ch.getString(1);
            tasks.add("Chấm bài: " + title + " của " + name);
        }
        if (ch != null) ch.close();

        // 3. Học phí chưa thu
        String tQuery = "SELECT t.month_year, st.full_name, t.total_amount FROM " + TABLE_TUITION + " t INNER JOIN " + TABLE_STUDENT +
                " st ON t.student_id = st.student_id WHERE st.tutor_id = ? AND t.is_paid = 0 AND t.total_amount > 0";
        Cursor ct = db.rawQuery(tQuery, new String[]{String.valueOf(tutorId)});
        NumberFormat nf = NumberFormat.getInstance(new Locale("vi", "VN"));
        while (ct != null && ct.moveToNext()) {
            String monthYear = ct.getString(0);
            String name = ct.getString(1);
            double amount = ct.getDouble(2);
            tasks.add("Thu học phí kỳ " + monthYear + " của " + name + " (" + nf.format(Math.round(amount)) + "đ)");
        }
        if (ct != null) ct.close();

        return tasks;
    }

    public List<String> getTodayTaskList(int tutorId, String todayDate) {
        return getTodayTaskList(tutorId, todayDate, todayDate);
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
        String altPrefix = parts[0] + "/" + parts[1]; // MM/YYYY

        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE_SESSION +
                        " WHERE student_id = ? AND status = 'Đã dạy' AND (session_date LIKE ? OR session_date LIKE ?) " +
                        "ORDER BY session_date ASC, start_time ASC",
                new String[]{String.valueOf(studentId), prefix + "%", "%" + altPrefix}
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
