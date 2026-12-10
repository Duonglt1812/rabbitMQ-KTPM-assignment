package com.message.queue.ltd.model;

import com.google.gson.Gson;

import java.util.Objects;
import java.util.UUID;

/**
 * Course registration event payload published to RabbitMQ.
 */
public record RegistrationMessage(
        String messageId,
        String studentId,
        String courseId,
        int credits
) {
    private static final Gson GSON = new Gson();

    public RegistrationMessage {
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("messageId must not be blank");
        }
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("studentId must not be blank");
        }
        if (courseId == null || courseId.isBlank()) {
            throw new IllegalArgumentException("courseId must not be blank");
        }
        if (credits <= 0) {
            throw new IllegalArgumentException("credits must be positive");
        }
    }

    /**
     * Creates a new registration message with a unique UUID messageId.
     */
    public static RegistrationMessage create(String studentId, String courseId, int credits) {
        return new RegistrationMessage(
                UUID.randomUUID().toString(),
                studentId.trim(),
                courseId.trim(),
                credits
        );
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static RegistrationMessage fromJson(String json) {
        Objects.requireNonNull(json, "json must not be null");
        RegistrationMessage parsed = GSON.fromJson(json, RegistrationMessage.class);
        if (parsed == null) {
            throw new IllegalArgumentException("Unable to parse RegistrationMessage from JSON");
        }
        return parsed;
    }
}
