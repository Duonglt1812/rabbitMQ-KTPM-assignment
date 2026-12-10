package com.message.queue.ltd.service;

import com.message.queue.ltd.model.RegistrationMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure business logic for maintaining each student's registered course schedule.
 */
public class ScheduleManager {

    private final Map<String, List<String>> studentCourses = new HashMap<>();
    private final Set<String> processedMessageIds = new HashSet<>();

    public record AddResult(boolean applied, List<String> courses) {
    }

    /**
     * Adds the course to the student's schedule while deduplicating repeated messageIds.
     */
    public synchronized AddResult addCourse(RegistrationMessage message) {
        List<String> courses = studentCourses.computeIfAbsent(message.studentId(), k -> new ArrayList<>());
        if (!processedMessageIds.add(message.messageId())) {
            return new AddResult(false, Collections.unmodifiableList(new ArrayList<>(courses)));
        }

        if (!courses.contains(message.courseId())) {
            courses.add(message.courseId());
        }
        return new AddResult(true, Collections.unmodifiableList(new ArrayList<>(courses)));
    }

    public synchronized List<String> getCoursesForStudent(String studentId) {
        List<String> courses = studentCourses.get(studentId);
        return courses == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(courses));
    }
}
