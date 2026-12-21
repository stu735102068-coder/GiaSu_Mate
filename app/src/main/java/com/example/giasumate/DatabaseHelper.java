package com.example.giasumate;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "giasumate.db";
    private static final int DATABASE_VERSION = 3;

    // Tên bảng và các cột theo quy chuẩn GSM-02 & GSM-09
    public static final String TABLE_SESSIONS = "sessions";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_SUBJECT = "subject";
    public static final String COLUMN_STUDENT_NAME = "student_name";
    public static final String COLUMN_ADDRESS = "address";
    public static final String COLUMN_SESSION_DATE = "session_date";
    public static final String COLUMN_START_TIME = "start_time";
    public static final String COLUMN_END_TIME = "end_time";
    public static final String COLUMN_STATUS = "status";
    public static final String COLUMN_LESSON_CONTENT = "lesson_content";
    public static final String COLUMN_FEEDBACK = "feedback";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_TABLE = "CREATE TABLE " + TABLE_SESSIONS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_SUBJECT + " TEXT, "
                + COLUMN_STUDENT_NAME + " TEXT, "
                + COLUMN_ADDRESS + " TEXT, "
                + COLUMN_SESSION_DATE + " TEXT, "
                + COLUMN_START_TIME + " TEXT, "
                + COLUMN_END_TIME + " TEXT, "
                + COLUMN_STATUS + " TEXT, "
                + COLUMN_LESSON_CONTENT + " TEXT, "
                + COLUMN_FEEDBACK + " TEXT)";
        db.execSQL(CREATE_TABLE);

        // Chèn dữ liệu mẫu ban đầu
        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_SESSIONS + " ADD COLUMN " + COLUMN_LESSON_CONTENT + " TEXT");
                db.execSQL("ALTER TABLE " + TABLE_SESSIONS + " ADD COLUMN " + COLUMN_FEEDBACK + " TEXT");
            } catch (Exception ignored) {
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
                onCreate(db);
            }
        }
    }

    private void seedInitialData(SQLiteDatabase db) {
        insertSample(db, "Tiếng Anh 8", "Trần Minh Anh", "18 Lê Văn Sỹ, Q.3", "07/12/2026", "15:00", "16:30", "Đã dạy", "Unit 5: Study Habits - Từ vựng & Ngữ pháp", "Học sinh hăng hái phát biểu, tiếp thu bài tốt.");
        insertSample(db, "Toán 10", "Nguyễn Văn An", "24 Nguyễn Thị Minh Khai, Q.1", "07/12/2026", "17:00", "18:30", "Sắp tới", "", "");

        insertSample(db, "Vật lý 11", "Lê Hoàng Nam", "102 Hùng Vương, Q.5", "08/12/2026", "08:00", "09:30", "Sắp tới", "", "");
        insertSample(db, "Hóa học 9", "Phạm Thu Hà", "55 Trần Hưng Đạo, Q.1", "08/12/2026", "14:00", "15:30", "Nghỉ bù", "", "");

        insertSample(db, "Ngữ văn 12", "Đỗ Mai Phương", "88 Võ Thị Sáu, Q.3", "09/12/2026", "19:00", "20:30", "Sắp tới", "", "");
        insertSample(db, "Toán 8", "Trần Minh Anh", "18 Lê Văn Sỹ, Q.3", "10/12/2026", "15:00", "16:30", "Sắp tới", "", "");
        insertSample(db, "Tiếng Anh 10", "Nguyễn Văn An", "24 Nguyễn Thị Minh Khai, Q.1", "11/12/2026", "17:00", "18:30", "Sắp tới", "", "");
    }

    private void insertSample(SQLiteDatabase db, String subject, String student, String address, String date, String startTime, String endTime, String status, String lessonContent, String feedback) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, subject);
        values.put(COLUMN_STUDENT_NAME, student);
        values.put(COLUMN_ADDRESS, address);
        values.put(COLUMN_SESSION_DATE, date);
        values.put(COLUMN_START_TIME, startTime);
        values.put(COLUMN_END_TIME, endTime);
        values.put(COLUMN_STATUS, status);
        values.put(COLUMN_LESSON_CONTENT, lessonContent);
        values.put(COLUMN_FEEDBACK, feedback);
        db.insert(TABLE_SESSIONS, null, values);
    }

    public long addSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, session.getSubject());
        values.put(COLUMN_STUDENT_NAME, session.getStudentName());
        values.put(COLUMN_ADDRESS, session.getAddress());
        values.put(COLUMN_SESSION_DATE, session.getDate());
        values.put(COLUMN_START_TIME, session.getStartTime());
        values.put(COLUMN_END_TIME, session.getEndTime());
        values.put(COLUMN_STATUS, session.getStatus());
        values.put(COLUMN_LESSON_CONTENT, session.getLessonContent());
        values.put(COLUMN_FEEDBACK, session.getFeedback());
        long id = db.insert(TABLE_SESSIONS, null, values);
        db.close();
        return id;
    }

    public int updateSession(Session session) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, session.getSubject());
        values.put(COLUMN_STUDENT_NAME, session.getStudentName());
        values.put(COLUMN_ADDRESS, session.getAddress());
        values.put(COLUMN_SESSION_DATE, session.getDate());
        values.put(COLUMN_START_TIME, session.getStartTime());
        values.put(COLUMN_END_TIME, session.getEndTime());
        values.put(COLUMN_STATUS, session.getStatus());
        values.put(COLUMN_LESSON_CONTENT, session.getLessonContent());
        values.put(COLUMN_FEEDBACK, session.getFeedback());

        int rows = db.update(TABLE_SESSIONS, values, COLUMN_ID + " = ?", new String[]{String.valueOf(session.getId())});
        db.close();
        return rows;
    }

    public int updateSessionAttendance(int id, String status, String lessonContent, String feedback) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_STATUS, status);
        values.put(COLUMN_LESSON_CONTENT, lessonContent);
        values.put(COLUMN_FEEDBACK, feedback);

        int rows = db.update(TABLE_SESSIONS, values, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }

    public int deleteSession(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_SESSIONS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }

    public Session getSessionById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        Session session = null;
        Cursor cursor = db.query(TABLE_SESSIONS, null, COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            String subject = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT));
            String studentName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STUDENT_NAME));
            String address = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ADDRESS));
            String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_DATE));
            String startTime = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_START_TIME));
            String endTime = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_END_TIME));
            String status = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));

            String lessonContent = "";
            int lessonIdx = cursor.getColumnIndex(COLUMN_LESSON_CONTENT);
            if (lessonIdx != -1) {
                lessonContent = cursor.getString(lessonIdx);
            }

            String feedback = "";
            int feedbackIdx = cursor.getColumnIndex(COLUMN_FEEDBACK);
            if (feedbackIdx != -1) {
                feedback = cursor.getString(feedbackIdx);
            }

            session = new Session(id, subject, studentName, address, date, startTime, endTime, status, lessonContent, feedback);
            cursor.close();
        }
        db.close();
        return session;
    }

    /**
     * Bước 12: Liên kết với chức năng tính học phí (Tiêu chí nghiệm thu quan trọng nhất của Issue 3)
     * Đếm tổng số buổi tính học phí của một học sinh (CHỈ tính các buổi có trạng thái 'Đã dạy')
     * Sử dụng SQL kết hợp mệnh đề WHERE và hàm tổng hợp COUNT()
     */
    public int countBillableSessionsForStudent(String studentName) {
        SQLiteDatabase db = this.getReadableDatabase();
        int count = 0;

        String sql = "SELECT COUNT(*) FROM " + TABLE_SESSIONS
                   + " WHERE " + COLUMN_STUDENT_NAME + " = ?"
                   + " AND " + COLUMN_STATUS + " = 'Đã dạy'";

        Cursor cursor = db.rawQuery(sql, new String[]{studentName});

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0); // Lấy kết quả hàm COUNT(*)
            }
            cursor.close();
        }

        db.close();
        return count;
    }

    public boolean hasScheduleConflict(String date, String newStartTime, String newEndTime, int currentSessionId) {
        SQLiteDatabase db = this.getReadableDatabase();
        boolean isConflict = false;

        String sql;
        String[] selectionArgs;

        if (currentSessionId != -1) {
            sql = "SELECT * FROM " + TABLE_SESSIONS
                + " WHERE " + COLUMN_SESSION_DATE + " = ?"
                + " AND " + COLUMN_ID + " != ?"
                + " AND ? < " + COLUMN_END_TIME
                + " AND ? > " + COLUMN_START_TIME;
            selectionArgs = new String[]{date, String.valueOf(currentSessionId), newStartTime, newEndTime};
        } else {
            sql = "SELECT * FROM " + TABLE_SESSIONS
                + " WHERE " + COLUMN_SESSION_DATE + " = ?"
                + " AND ? < " + COLUMN_END_TIME
                + " AND ? > " + COLUMN_START_TIME;
            selectionArgs = new String[]{date, newStartTime, newEndTime};
        }

        Cursor cursor = db.rawQuery(sql, selectionArgs);

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                isConflict = true;
            }
            cursor.close();
        }

        db.close();
        return isConflict;
    }

    public List<Session> getSessionsByDate(String selectedDate) {
        return getSessionsByDateAndStatus(selectedDate, "Tất cả");
    }

    public List<Session> getSessionsByDateAndStatus(String selectedDate, String status) {
        List<Session> sessionList = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        String sql;
        String[] selectionArgs;

        if ("Tất cả".equalsIgnoreCase(status) || status == null || status.isEmpty()) {
            sql = "SELECT * FROM " + TABLE_SESSIONS
                + " WHERE " + COLUMN_SESSION_DATE + " = ?"
                + " ORDER BY " + COLUMN_START_TIME + " ASC";
            selectionArgs = new String[]{selectedDate};
        } else {
            sql = "SELECT * FROM " + TABLE_SESSIONS
                + " WHERE " + COLUMN_SESSION_DATE + " = ?"
                + " AND " + COLUMN_STATUS + " = ?"
                + " ORDER BY " + COLUMN_START_TIME + " ASC";
            selectionArgs = new String[]{selectedDate, status};
        }

        Cursor cursor = db.rawQuery(sql, selectionArgs);

        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID));
                String subject = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SUBJECT));
                String studentName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STUDENT_NAME));
                String address = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ADDRESS));
                String date = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SESSION_DATE));
                String startTime = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_START_TIME));
                String endTime = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_END_TIME));
                String sessionStatus = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_STATUS));

                String lessonContent = "";
                int lessonIdx = cursor.getColumnIndex(COLUMN_LESSON_CONTENT);
                if (lessonIdx != -1) {
                    lessonContent = cursor.getString(lessonIdx);
                }

                String feedback = "";
                int feedbackIdx = cursor.getColumnIndex(COLUMN_FEEDBACK);
                if (feedbackIdx != -1) {
                    feedback = cursor.getString(feedbackIdx);
                }

                Session session = new Session(id, subject, studentName, address, date, startTime, endTime, sessionStatus, lessonContent, feedback);
                sessionList.add(session);
            } while (cursor.moveToNext());

            cursor.close();
        }

        db.close();
        return sessionList;
    }
}