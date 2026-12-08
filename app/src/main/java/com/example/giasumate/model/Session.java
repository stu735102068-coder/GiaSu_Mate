package com.example.giasumate.model;

public class Session {
    private int session_id;
    private int studentId;
    private String sessionDate; // YYYY-MM-DD
    private String startTime;   // HH:mm
    private String endTime;     // HH:mm
    private String status;      // "Sắp tới", "Đã dạy", "Nghỉ bù"
    private String lessonContent;
    private String feedback;

    public Session() {
    }

    public Session(int session_id, int studentId, String sessionDate, String startTime,
                   String endTime, String status, String lessonContent, String feedback) {
        this.session_id = session_id;
        this.studentId = studentId;
        this.sessionDate = sessionDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.lessonContent = lessonContent;
        this.feedback = feedback;
    }

    public int getSession_id() { return session_id; }
    public void setSession_id(int session_id) { this.session_id = session_id; }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }

    public String getSessionDate() { return sessionDate; }
    public void setSessionDate(String sessionDate) { this.sessionDate = sessionDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getLessonContent() { return lessonContent; }
    public void setLessonContent(String lessonContent) { this.lessonContent = lessonContent; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
}