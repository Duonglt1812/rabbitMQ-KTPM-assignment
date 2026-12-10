package com.message.queue.ltd.service;

import com.message.queue.ltd.model.RegistrationMessage;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure business logic for tracking enrolled student counts per course.
 */
public class CourseStatsManager {

    private final Map<String, Set<String>> courseEnrolledStudents = new HashMap<>();
    private final Set<String> processedMessageIds = new HashSet<>();

    public record StatsResult(boolean applied, int enrolledCount) {
    }

    /**
     * Records a student enrollment for a course while deduplicating repeated messageIds.
     */
    public synchronized StatsResult recordEnrollment(RegistrationMessage message) {
        Set<String> students = courseEnrolledStudents.computeIfAbsent(message.courseId(), k -> new LinkedHashSet<>());
        if (!processedMessageIds.add(message.messageId())) {
            return new StatsResult(false, students.size());
        }

        students.add(message.studentId());
        return new StatsResult(true, students.size());
    }

    public synchronized int getEnrolledCount(String courseId) {
        Set<String> students = courseEnrolledStudents.get(courseId);
        return students == null ? 0 : students.size();
    }
}
