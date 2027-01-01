package com.example.giasumate;

public class DayModel {
    private String thu;       // e.g., "T2"
    private String ngay;      // e.g., "07"
    private String fullDate;  // e.g., "07/12/2026"
    private boolean isSelected;

    public DayModel(String thu, String ngay, String fullDate, boolean isSelected) {
        this.thu = thu;
        this.ngay = ngay;
        this.fullDate = fullDate;
        this.isSelected = isSelected;
    }

    public String getThu() {
        return thu;
    }

    public void setThu(String thu) {
        this.thu = thu;
    }

    public String getNgay() {
        return ngay;
    }

    public void setNgay(String ngay) {
        this.ngay = ngay;
    }

    public String getFullDate() {
        return fullDate;
    }

    public void setFullDate(String fullDate) {
        this.fullDate = fullDate;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }
}