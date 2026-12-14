package com.example.giasumate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.giasumate.model.Homework;
import com.example.giasumate.model.HomeworkRules;

import org.junit.Test;

public class HomeworkUnitTest {

    @Test
    public void score_insideRange_isValid() {
        assertTrue(HomeworkRules.isValidScore(0));
        assertTrue(HomeworkRules.isValidScore(5.25));
        assertTrue(HomeworkRules.isValidScore(10));
    }

    @Test
    public void score_outsideRange_isInvalid() {
        assertFalse(HomeworkRules.isValidScore(-0.01));
        assertFalse(HomeworkRules.isValidScore(10.01));
        assertFalse(HomeworkRules.isValidScore(Double.NaN));
        assertFalse(HomeworkRules.isValidScore(Double.POSITIVE_INFINITY));
    }

    @Test
    public void parseScore_acceptsValidInput() {
        assertEquals(0.0, HomeworkRules.parseScore("0"), 0.0);
        assertEquals(10.0, HomeworkRules.parseScore("10"), 0.0);
        assertEquals(8.5, HomeworkRules.parseScore(" 8.5 "), 0.0);
        assertEquals(7.75, HomeworkRules.parseScore("7,75"), 0.0);
    }

    @Test
    public void parseScore_rejectsInvalidInput() {
        assertNull(HomeworkRules.parseScore(null));
        assertNull(HomeworkRules.parseScore(""));
        assertNull(HomeworkRules.parseScore("abc"));
        assertNull(HomeworkRules.parseScore("-1"));
        assertNull(HomeworkRules.parseScore("10.5"));
        assertNull(HomeworkRules.parseScore("11"));
        assertNull(HomeworkRules.parseScore("1e1"));
        assertNull(HomeworkRules.parseScore("NaN"));
        assertNull(HomeworkRules.parseScore("8.555"));
    }

    @Test
    public void flow_pendingToSubmittedToGraded() {
        String status = HomeworkRules.STATUS_PENDING;
        assertFalse(HomeworkRules.canGrade(status));

        status = HomeworkRules.statusAfterImageAdded(status);
        assertEquals(HomeworkRules.STATUS_SUBMITTED, status);
        assertTrue(HomeworkRules.canGrade(status));

        status = HomeworkRules.statusAfterGrading(status);
        assertEquals(HomeworkRules.STATUS_GRADED, status);
    }

    @Test
    public void grading_pendingHomework_isRejected() {
        assertThrows(IllegalStateException.class,
                () -> HomeworkRules.statusAfterGrading(HomeworkRules.STATUS_PENDING));
    }

    @Test
    public void transitions_onlyAllowedSteps() {
        assertTrue(HomeworkRules.canTransition(HomeworkRules.STATUS_PENDING, HomeworkRules.STATUS_SUBMITTED));
        assertFalse(HomeworkRules.canTransition(HomeworkRules.STATUS_PENDING, HomeworkRules.STATUS_GRADED));
        assertTrue(HomeworkRules.canTransition(HomeworkRules.STATUS_SUBMITTED, HomeworkRules.STATUS_GRADED));
        assertFalse(HomeworkRules.canTransition(HomeworkRules.STATUS_SUBMITTED, HomeworkRules.STATUS_PENDING));
        assertTrue(HomeworkRules.canTransition(HomeworkRules.STATUS_GRADED, HomeworkRules.STATUS_GRADED));
        assertFalse(HomeworkRules.canTransition(HomeworkRules.STATUS_GRADED, HomeworkRules.STATUS_PENDING));
        assertFalse(HomeworkRules.canTransition("Khác", HomeworkRules.STATUS_SUBMITTED));
    }

    @Test
    public void newImageOnGradedHomework_returnsToSubmitted() {
        assertEquals(HomeworkRules.STATUS_SUBMITTED,
                HomeworkRules.statusAfterImageAdded(HomeworkRules.STATUS_GRADED));
    }

    @Test
    public void normalizeLink_addsHttpsWhenMissing() {
        assertNull(HomeworkRules.normalizeLink(null));
        assertNull(HomeworkRules.normalizeLink("   "));
        assertNull(HomeworkRules.normalizeLink("not a link"));
        assertEquals("https://drive.google.com/abc", HomeworkRules.normalizeLink(" drive.google.com/abc "));
        assertEquals("http://example.com", HomeworkRules.normalizeLink("http://example.com"));
        assertEquals("https://example.com", HomeworkRules.normalizeLink("https://example.com"));
    }

    @Test
    public void formatting_matchesDesign() {
        assertEquals("9", HomeworkRules.formatScore(9));
        assertEquals("8.5", HomeworkRules.formatScore(8.5));
        assertEquals("9.0", HomeworkRules.formatScoreDetail(9));
        assertEquals("8.75", HomeworkRules.formatScoreDetail(8.75));
        assertEquals("10/12/2026", HomeworkRules.toDisplayDate("2026-12-10"));
        assertEquals("Đã nộp · Hôm nay, 14:20",
                HomeworkRules.submittedLabel("2026-12-14 14:20", "2026-12-14", "2026-12-13"));
        assertEquals("Đã nộp · Hôm qua, 20:05",
                HomeworkRules.submittedLabel("2026-12-13 20:05", "2026-12-14", "2026-12-13"));
    }

    @Test
    public void overdue_onlyForPendingPastDeadline() {
        assertTrue(HomeworkRules.isOverdue(HomeworkRules.STATUS_PENDING, "2026-12-01", "2026-12-14"));
        assertFalse(HomeworkRules.isOverdue(HomeworkRules.STATUS_PENDING, "2026-12-14", "2026-12-14"));
        assertFalse(HomeworkRules.isOverdue(HomeworkRules.STATUS_SUBMITTED, "2026-12-01", "2026-12-14"));
    }

    @Test
    public void assignmentKey_fallsBackToHomeworkId() {
        Homework hw = new Homework();
        hw.setHomework_id(42);
        assertEquals("hw-42", HomeworkRules.assignmentKeyOf(hw));
        hw.setAssignmentKey("abc");
        assertEquals("abc", HomeworkRules.assignmentKeyOf(hw));
    }
}
