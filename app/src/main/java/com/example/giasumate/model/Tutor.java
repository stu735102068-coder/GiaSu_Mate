package com.example.giasumate.model;

public class Tutor {
    private int tutor_id;
    private String firebase_uid;
    private String fullName;
    private String email;
    private String phone;
    private String subject;

    public Tutor() {
    }

    public Tutor(int tutor_id, String firebase_uid, String fullName, String email, String phone, String subject) {
        this.tutor_id = tutor_id;
        this.firebase_uid = firebase_uid;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.subject = subject;
    }

    public int getTutor_id() { return tutor_id; }
    public void setTutor_id(int tutor_id) { this.tutor_id = tutor_id; }

    public String getFirebase_uid() { return firebase_uid; }
    public void setFirebase_uid(String firebase_uid) { this.firebase_uid = firebase_uid; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
}