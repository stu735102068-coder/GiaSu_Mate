package com.example.giasumate.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import java.util.regex.Pattern;

public final class HomeworkRules {

    public static final String STATUS_PENDING = "Chưa nộp";
    public static final String STATUS_SUBMITTED = "Chờ chấm";
    public static final String STATUS_GRADED = "Đã chấm";

    public static final double MIN_SCORE = 0.0;
    public static final double MAX_SCORE = 10.0;

    private static final Pattern SCORE_PATTERN = Pattern.compile("^\\d{1,2}(\\.\\d{1,2})?$");
    private static final Pattern SCHEME_PATTERN = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*://.*");
    private static final Pattern ISO_DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    private HomeworkRules() {
    }

    public static boolean isValidStatus(String status) {
        return STATUS_PENDING.equals(status)
                || STATUS_SUBMITTED.equals(status)
                || STATUS_GRADED.equals(status);
    }

    public static boolean isValidTitle(String title) {
        return title != null && !title.trim().isEmpty();
    }

    public static boolean isValidScore(double score) {
        return !Double.isNaN(score) && score >= MIN_SCORE && score <= MAX_SCORE;
    }

    public static Double parseScore(String input) {
        if (input == null) return null;
        String value = input.trim().replace(',', '.');
        if (!SCORE_PATTERN.matcher(value).matches()) return null;
        double score = Double.parseDouble(value);
        return isValidScore(score) ? score : null;
    }

    public static boolean canTransition(String from, String to) {
        if (!isValidStatus(from) || !isValidStatus(to)) return false;
        switch (from) {
            case STATUS_PENDING:
                return STATUS_SUBMITTED.equals(to);
            case STATUS_SUBMITTED:
                return STATUS_SUBMITTED.equals(to) || STATUS_GRADED.equals(to);
            case STATUS_GRADED:
                return STATUS_GRADED.equals(to) || STATUS_SUBMITTED.equals(to);
            default:
                return false;
        }
    }

    public static String statusAfterImageAdded(String current) {
        String from = current == null ? STATUS_PENDING : current;
        if (!canTransition(from, STATUS_SUBMITTED)) {
            throw new IllegalStateException("Không thể chuyển từ " + current + " sang " + STATUS_SUBMITTED);
        }
        return STATUS_SUBMITTED;
    }

    public static boolean canGrade(String status) {
        return canTransition(status, STATUS_GRADED);
    }

    public static String statusAfterGrading(String current) {
        if (!canGrade(current)) {
            throw new IllegalStateException("Bài tập chưa có bài làm để chấm");
        }
        return STATUS_GRADED;
    }

    public static int sortOrder(String status) {
        if (STATUS_SUBMITTED.equals(status)) return 0;
        if (STATUS_GRADED.equals(status)) return 1;
        if (STATUS_PENDING.equals(status)) return 2;
        return 3;
    }

    public static int compareForList(Homework a, Homework b) {
        int byStatus = Integer.compare(sortOrder(a.getStatus()), sortOrder(b.getStatus()));
        if (byStatus != 0) return byStatus;
        if (STATUS_PENDING.equals(a.getStatus())) {
            return nullToEmpty(a.getDeadline()).compareTo(nullToEmpty(b.getDeadline()));
        }
        return nullToEmpty(b.getSubmittedAt()).compareTo(nullToEmpty(a.getSubmittedAt()));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public static String normalizeLink(String raw) {
        if (raw == null) return null;
        String link = raw.trim();
        if (link.isEmpty() || link.contains(" ")) return null;
        if (SCHEME_PATTERN.matcher(link).matches()) return link;
        return "https://" + link;
    }

    public static String formatScore(double score) {
        return BigDecimal.valueOf(score)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

    public static String toDisplayDate(String isoDate) {
        if (isoDate == null || !ISO_DATE_PATTERN.matcher(isoDate).matches()) {
            return isoDate == null ? "" : isoDate;
        }
        return isoDate.substring(8, 10) + "/" + isoDate.substring(5, 7) + "/" + isoDate.substring(0, 4);
    }

    public static boolean isOverdue(String status, String deadline, String today) {
        return STATUS_PENDING.equals(status)
                && deadline != null && today != null
                && deadline.compareTo(today) < 0;
    }

    public static String newAssignmentKey() {
        return UUID.randomUUID().toString();
    }

    public static String assignmentKeyOf(Homework homework) {
        String key = homework.getAssignmentKey();
        return key == null || key.isEmpty() ? "hw-" + homework.getHomework_id() : key;
    }

    public static String formatScoreDetail(double score) {
        BigDecimal value = BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        if (value.scale() < 1) value = value.setScale(1, RoundingMode.UNNECESSARY);
        return value.toPlainString();
    }

    public static String listBadgeLabel(String status) {
        return STATUS_GRADED.equals(status) ? "Đã chấm điểm" : status;
    }

    public static String submittedLabel(String submittedAt, String today, String yesterday) {
        if (submittedAt == null || submittedAt.length() < 16) return "Đã nộp";
        String date = submittedAt.substring(0, 10);
        String time = submittedAt.substring(11, 16);
        String day;
        if (date.equals(today)) {
            day = "Hôm nay";
        } else if (date.equals(yesterday)) {
            day = "Hôm qua";
        } else {
            day = date.substring(8, 10) + "/" + date.substring(5, 7);
        }
        return "Đã nộp · " + day + ", " + time;
    }
}
