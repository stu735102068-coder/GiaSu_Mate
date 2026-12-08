package com.example.giasumate.model;

public class Tuition {
    private int tuition_id;
    private int studentId;
    private String monthYear; // MM/YYYY
    private int totalSessions;
    private double totalAmount;
    private int isPaid;       // 0: Chưa thu, 1: Đã thu
    private String paidDate;

    public Tuition() {
    }

    public Tuition(int tuition_id, int studentId, String monthYear, int totalSessions,
                   double totalAmount, int isPaid, String paidDate) {
        this.tuition_id = tuition_id;
        this.studentId = studentId;
        this.monthYear = monthYear;
        this.totalSessions = totalSessions;
        this.totalAmount = totalAmount;
        this.isPaid = isPaid;
        this.paidDate = paidDate;
    }

    public int getTuition_id() { return tuition_id; }
    public void setTuition_id(int tuition_id) { this.tuition_id = tuition_id; }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }

    public String getMonthYear() { return monthYear; }
    public void setMonthYear(String monthYear) { this.monthYear = monthYear; }

    public int getTotalSessions() { return totalSessions; }
    public void setTotalSessions(int totalSessions) { this.totalSessions = totalSessions; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public int getIsPaid() { return isPaid; }
    public void setIsPaid(int isPaid) { this.isPaid = isPaid; }

    public String getPaidDate() { return paidDate; }
    public void setPaidDate(String paidDate) { this.paidDate = paidDate; }
}