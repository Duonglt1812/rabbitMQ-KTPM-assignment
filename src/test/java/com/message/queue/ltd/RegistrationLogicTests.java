package com.message.queue.ltd;

import com.message.queue.ltd.model.RegistrationMessage;
import com.message.queue.ltd.service.CourseStatsManager;
import com.message.queue.ltd.service.ScheduleManager;
import com.message.queue.ltd.service.TuitionCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationLogicTests {

    @Test
    void registrationMessageJsonRoundTrip() {
        RegistrationMessage original = RegistrationMessage.create("SV001", "INT3306", 3);
        String json = original.toJson();
        RegistrationMessage decoded = RegistrationMessage.fromJson(json);

        assertEquals(original, decoded);
        assertEquals("SV001", decoded.studentId());
        assertEquals("INT3306", decoded.courseId());
        assertEquals(3, decoded.credits());
        assertNotNull(decoded.messageId());
        assertFalse(decoded.messageId().isBlank());
    }

    @Test
    void registrationMessageRejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("", "CS101", 3));
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("SV001", " ", 3));
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("SV001", "CS101", 0));
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("SV001", "CS101", -2));
    }

    @Test
    void tuitionCalculatorAccumulatesAndDeduplicatesByMessageId() {
        TuitionCalculator calculator = new TuitionCalculator(500_000L);
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "CS101", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV001", "CS102", 4);

        TuitionCalculator.ProcessResult r1 = calculator.process(m1, true);
        assertTrue(r1.applied());
        assertEquals(1_500_000L, r1.addedAmount());
        assertEquals(1_500_000L, r1.studentTotal());

        TuitionCalculator.ProcessResult r2 = calculator.process(m2, true);
        assertTrue(r2.applied());
        assertEquals(2_000_000L, r2.addedAmount());
        assertEquals(3_500_000L, r2.studentTotal());

        // Re-sending m1 with dedup enabled must NOT double-count tuition
        TuitionCalculator.ProcessResult dupWithDedup = calculator.process(m1, true);
        assertFalse(dupWithDedup.applied());
        assertEquals(0L, dupWithDedup.addedAmount());
        assertEquals(3_500_000L, calculator.getTotalForStudent("SV001"));

        // With dedup disabled, duplicate m1 WILL double-count tuition (Question 5 reproduction)
        TuitionCalculator.ProcessResult dupWithoutDedup = calculator.process(m1, false);
        assertTrue(dupWithoutDedup.applied());
        assertEquals(1_500_000L, dupWithoutDedup.addedAmount());
        assertEquals(5_000_000L, calculator.getTotalForStudent("SV001"));
    }

    @Test
    void scheduleManagerAddsCoursesAndIgnoresDuplicateMessageId() {
        ScheduleManager manager = new ScheduleManager();
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "CS101", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV001", "CS102", 4);

        ScheduleManager.AddResult first = manager.addCourse(m1);
        assertTrue(first.applied());
        assertEquals(List.of("CS101"), first.courses());

        ScheduleManager.AddResult duplicate = manager.addCourse(m1);
        assertFalse(duplicate.applied());
        assertEquals(List.of("CS101"), duplicate.courses());

        ScheduleManager.AddResult second = manager.addCourse(m2);
        assertTrue(second.applied());
        assertEquals(List.of("CS101", "CS102"), second.courses());
    }

    @Test
    void courseStatsManagerCountsDistinctStudentsAndDeduplicates() {
        CourseStatsManager stats = new CourseStatsManager();
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "CS101", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV002", "CS101", 3);

        CourseStatsManager.StatsResult r1 = stats.recordEnrollment(m1);
        assertTrue(r1.applied());
        assertEquals(1, r1.enrolledCount());

        // Resent m1 is skipped
        CourseStatsManager.StatsResult dup = stats.recordEnrollment(m1);
        assertFalse(dup.applied());
        assertEquals(1, dup.enrolledCount());

        CourseStatsManager.StatsResult r2 = stats.recordEnrollment(m2);
        assertTrue(r2.applied());
        assertEquals(2, r2.enrolledCount());
        assertEquals(2, stats.getEnrolledCount("CS101"));
    }
}
