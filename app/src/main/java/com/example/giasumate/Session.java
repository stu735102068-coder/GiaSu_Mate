package com.example.giasumate;

public class Session {
    private int id;
    private String subject;      // Tên môn học
    private String studentName;  // Tên học sinh
    private String address;      // Địa chỉ dạy học
    private String date;         // Ngày dạy
    private String startTime;    // Giờ bắt đầu
    private String endTime;      // Giờ kết thúc
    private String status;       // Trạng thái (Sắp tới, Đã dạy, Nghỉ bù)

    public Session() {
    }

    public Session(int id, String subject, String studentName, String address, String date, String startTime, String endTime, String status) {
        this.id = id;
        this.subject = subject;
        this.studentName = studentName;
        this.address = address;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public Session(String subject, String studentName, String address, String date, String startTime, String endTime, String status) {
        this.subject = subject;
        this.studentName = studentName;
        this.address = address;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}