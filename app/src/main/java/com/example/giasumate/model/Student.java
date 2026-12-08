package com.example.giasumate.model;

public class Student {
    private int student_id;
    private int tutor_id;
    private String fullName;
    private String gradeSubject;
    private String parentName;
    private String parentPhone;
    private String parentEmail;
    private String address;
    private double feePerSession;
    private String avatarUri;
    private String status; // "Đang học" hoặc "Tạm nghỉ"
    private String note;

    public Student() {
    }

    public Student(int student_id, int tutor_id, String fullName, String gradeSubject, String parentName,
                   String parentPhone, String parentEmail, String address, double feePerSession,
                   String avatarUri, String status, String note) {
        this.student_id = student_id;
        this.tutor_id = tutor_id;
        this.fullName = fullName;
        this.gradeSubject = gradeSubject;
        this.parentName = parentName;
        this.parentPhone = parentPhone;
        this.parentEmail = parentEmail;
        this.address = address;
        this.feePerSession = feePerSession;
        this.avatarUri = avatarUri;
        this.status = status;
        this.note = note;
    }

    public int getStudent_id() { return student_id; }
    public void setStudent_id(int student_id) { this.student_id = student_id; }

    public int getTutor_id() { return tutor_id; }
    public void setTutor_id(int tutor_id) { this.tutor_id = tutor_id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getGradeSubject() { return gradeSubject; }
    public void setGradeSubject(String gradeSubject) { this.gradeSubject = gradeSubject; }

    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }

    public String getParentPhone() { return parentPhone; }
    public void setParentPhone(String parentPhone) { this.parentPhone = parentPhone; }

    public String getParentEmail() { return parentEmail; }
    public void setParentEmail(String parentEmail) { this.parentEmail = parentEmail; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public double getFeePerSession() { return feePerSession; }
    public void setFeePerSession(double feePerSession) { this.feePerSession = feePerSession; }

    public String getAvatarUri() { return avatarUri; }
    public void setAvatarUri(String avatarUri) { this.avatarUri = avatarUri; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}