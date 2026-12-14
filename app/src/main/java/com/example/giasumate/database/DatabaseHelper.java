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
    public static final int DATABASE_VERSION = 1;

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

        Tutor existing = getTutorByUid(tutor.getFirebase_uid());
        if (existing != null) {
            db.update(TABLE_TUTOR, values, "firebase_uid = ?", new String[]{tutor.getFirebase_uid()});
            return existing.getTutor_id();
        }
        return db.insert(TABLE_TUTOR, null, values);
    }

    public Tutor getTutorByUid(String firebaseUid) {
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
        return db.insertWithOnConflict(TABLE_HOMEWORK, null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int updateHomework(Homework hw) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("title", hw.getTitle());
        values.put("description", hw.getDescription());
        values.put("deadline", hw.getDeadline());
        values.put("status", hw.getStatus());
        values.put("score", hw.getScore());
        values.put("image_uri", hw.getImageUri());
        return db.update(TABLE_HOMEWORK, values, "homework_id = ?", new String[]{String.valueOf(hw.getHomework_id())});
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
            list.add(new Homework(
                    c.getInt(0), c.getInt(1), c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5), c.getDouble(6), c.getString(7)
            ));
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