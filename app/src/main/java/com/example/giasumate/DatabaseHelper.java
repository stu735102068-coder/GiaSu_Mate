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
    private static final int DATABASE_VERSION = 2;

    // Tên bảng và các cột theo quy chuẩn GSM-02
    public static final String TABLE_SESSIONS = "sessions";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_SUBJECT = "subject";
    public static final String COLUMN_STUDENT_NAME = "student_name";
    public static final String COLUMN_ADDRESS = "address";
    public static final String COLUMN_SESSION_DATE = "session_date";
    public static final String COLUMN_START_TIME = "start_time";
    public static final String COLUMN_END_TIME = "end_time";
    public static final String COLUMN_STATUS = "status";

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
                + COLUMN_STATUS + " TEXT)";
        db.execSQL(CREATE_TABLE);

        // Chèn dữ liệu mẫu ban đầu
        seedInitialData(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SESSIONS);
        onCreate(db);
    }

    private void seedInitialData(SQLiteDatabase db) {
        // Dữ liệu mẫu theo định dạng ngày dd/MM/yyyy và yyyy-MM-dd
        insertSample(db, "Tiếng Anh 8", "Trần Minh Anh", "18 Lê Văn Sỹ, Q.3", "07/12/2026", "15:00", "16:30", "Đã dạy");
        insertSample(db, "Toán 10", "Nguyễn Văn An", "24 Nguyễn Thị Minh Khai, Q.1", "07/12/2026", "17:00", "18:30", "Sắp tới");

        insertSample(db, "Vật lý 11", "Lê Hoàng Nam", "102 Hùng Vương, Q.5", "08/12/2026", "08:00", "09:30", "Sắp tới");
        insertSample(db, "Hóa học 9", "Phạm Thu Hà", "55 Trần Hưng Đạo, Q.1", "08/12/2026", "14:00", "15:30", "Nghỉ bù");

        insertSample(db, "Ngữ văn 12", "Đỗ Mai Phương", "88 Võ Thị Sáu, Q.3", "09/12/2026", "19:00", "20:30", "Sắp tới");
        insertSample(db, "Toán 8", "Trần Minh Anh", "18 Lê Văn Sỹ, Q.3", "10/12/2026", "15:00", "16:30", "Sắp tới");
        insertSample(db, "Tiếng Anh 10", "Nguyễn Văn An", "24 Nguyễn Thị Minh Khai, Q.1", "11/12/2026", "17:00", "18:30", "Sắp tới");
    }

    private void insertSample(SQLiteDatabase db, String subject, String student, String address, String date, String startTime, String endTime, String status) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_SUBJECT, subject);
        values.put(COLUMN_STUDENT_NAME, student);
        values.put(COLUMN_ADDRESS, address);
        values.put(COLUMN_SESSION_DATE, date);
        values.put(COLUMN_START_TIME, startTime);
        values.put(COLUMN_END_TIME, endTime);
        values.put(COLUMN_STATUS, status);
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
        long id = db.insert(TABLE_SESSIONS, null, values);
        db.close();
        return id;
    }

    /**
     * Phương thức 6.2: Lấy tất cả các buổi dạy theo ngày (không lọc trạng thái)
     * Tham khảo Chương 4, trang 32–34 (phương thức getAllUser)
     */
    public List<Session> getSessionsByDate(String selectedDate) {
        return getSessionsByDateAndStatus(selectedDate, "Tất cả");
    }

    /**
     * Phương thức 6.3: Truy vấn danh sách các buổi dạy theo ngày và trạng thái
     * Áp dụng rawQuery(), getReadableDatabase(), moveToFirst(), moveToNext(), close()
     */
    public List<Session> getSessionsByDateAndStatus(String selectedDate, String status) {
        // 1. Khởi tạo danh sách rỗng
        List<Session> sessionList = new ArrayList<>();

        // 2. Mở kết nối cơ sở dữ liệu ở chế độ đọc
        SQLiteDatabase db = this.getReadableDatabase();

        String sql;
        String[] selectionArgs;

        // 3 & 4. Kiểm tra trạng thái bộ lọc và thực hiện câu truy vấn tương ứng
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

        // Thực thi câu lệnh SQL dùng rawQuery() theo đúng giáo trình Chương 4
        Cursor cursor = db.rawQuery(sql, selectionArgs);

        // 5, 6 & 7. Duyệt các dòng dữ liệu bằng Cursor và chuyển thành đối tượng Session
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

                Session session = new Session(id, subject, studentName, address, date, startTime, endTime, sessionStatus);
                sessionList.add(session);
            } while (cursor.moveToNext());

            cursor.close();
        }

        // 8. Đóng kết nối cơ sở dữ liệu
        db.close();

        return sessionList;
    }
}