package com.message.queue.ltd;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RegistrationLogicTests {

    @Test
    void messageJsonRoundTrip() {
        RegistrationMessage original = RegistrationMessage.create("SV001", "INT3110", 3);
        RegistrationMessage decoded = RegistrationMessage.fromJson(original.toJson());

        assertEquals(original, decoded);
        assertEquals("SV001", decoded.studentId());
        assertEquals("INT3110", decoded.courseId());
        assertEquals(3, decoded.credits());
        assertFalse(decoded.messageId().isBlank());
    }

    @Test
    void rejectsInvalidMessageInputs() {
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("", "INT3110", 3));
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("SV001", " ", 3));
        assertThrows(IllegalArgumentException.class, () -> RegistrationMessage.create("SV001", "INT3110", 0));
    }

    @Test
    void tuitionAccumulatesAndSkipsDuplicatesWhenDedupEnabled() {
        TuitionConsumer dedupOn = new TuitionConsumer(true);
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "INT3110", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV001", "INT2210", 4);

        assertTrue(dedupOn.processMessage(m1));
        assertEquals(1_500_000L, dedupOn.getTotal("SV001"));

        assertTrue(dedupOn.processMessage(m2));
        assertEquals(3_500_000L, dedupOn.getTotal("SV001"));

        assertFalse(dedupOn.processMessage(m1));
        assertEquals(3_500_000L, dedupOn.getTotal("SV001"));

        TuitionConsumer dedupOff = new TuitionConsumer(false);
        assertTrue(dedupOff.processMessage(m1));
        assertTrue(dedupOff.processMessage(m1));
        assertEquals(3_000_000L, dedupOff.getTotal("SV001"));
    }

    @Test
    void scheduleAddsCoursesWithoutDuplicateMessageId() {
        ScheduleConsumer consumer = new ScheduleConsumer();
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "INT3110", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV001", "INT3306", 3);

        assertTrue(consumer.processMessage(m1));
        assertFalse(consumer.processMessage(m1));
        assertTrue(consumer.processMessage(m2));
        assertEquals(List.of("INT3110", "INT3306"), consumer.getCourses("SV001"));
    }

    @Test
    void courseStatsCountsUniqueStudents() {
        CourseStatsConsumer consumer = new CourseStatsConsumer();
        RegistrationMessage m1 = RegistrationMessage.create("SV001", "INT3110", 3);
        RegistrationMessage m2 = RegistrationMessage.create("SV002", "INT3110", 3);

        assertTrue(consumer.processMessage(m1));
        assertFalse(consumer.processMessage(m1));
        assertTrue(consumer.processMessage(m2));
        assertEquals(2, consumer.getCount("INT3110"));
    }
}
