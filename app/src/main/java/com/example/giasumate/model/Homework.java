package com.example.giasumate.model;

public class Homework {
    private int homework_id;
    private int studentId;
    private String title;
    private String description;
    private String deadline;  // YYYY-MM-DD
    private String status;    // "Chưa nộp", "Chờ chấm", "Đã chấm"
    private double score;
    private String imageUri;
    private String feedback;
    private String referenceLink;
    private String assignmentKey;
    private String attachmentUri;
    private String submittedAt;

    public Homework() {
    }

    public Homework(int homework_id, int studentId, String title, String description,
                    String deadline, String status, double score, String imageUri) {
        this.homework_id = homework_id;
        this.studentId = studentId;
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.status = status;
        this.score = score;
        this.imageUri = imageUri;
    }

    public Homework(Homework other) {
        this(other.homework_id, other.studentId, other.title, other.description,
                other.deadline, other.status, other.score, other.imageUri);
        this.feedback = other.feedback;
        this.referenceLink = other.referenceLink;
        this.assignmentKey = other.assignmentKey;
        this.attachmentUri = other.attachmentUri;
        this.submittedAt = other.submittedAt;
    }

    public int getHomework_id() { return homework_id; }
    public void setHomework_id(int homework_id) { this.homework_id = homework_id; }

    public int getStudentId() { return studentId; }
    public void setStudentId(int studentId) { this.studentId = studentId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public String getImageUri() { return imageUri; }
    public void setImageUri(String imageUri) { this.imageUri = imageUri; }

    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }

    public String getReferenceLink() { return referenceLink; }
    public void setReferenceLink(String referenceLink) { this.referenceLink = referenceLink; }

    public String getAssignmentKey() { return assignmentKey; }
    public void setAssignmentKey(String assignmentKey) { this.assignmentKey = assignmentKey; }

    public String getAttachmentUri() { return attachmentUri; }
    public void setAttachmentUri(String attachmentUri) { this.attachmentUri = attachmentUri; }

    public String getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(String submittedAt) { this.submittedAt = submittedAt; }
}
