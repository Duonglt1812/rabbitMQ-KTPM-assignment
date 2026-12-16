package com.message.queue.ltd;

import com.google.gson.Gson;

import java.util.UUID;

public record RegistrationMessage(
        String messageId,
        String studentId,
        String courseId,
        int credits
) {
    private static final Gson GSON = new Gson();

    public RegistrationMessage {
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("messageId không được để trống");
        }
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Mã sinh viên không được để trống");
        }
        if (courseId == null || courseId.isBlank()) {
            throw new IllegalArgumentException("Mã môn học không được để trống");
        }
        if (credits <= 0) {
            throw new IllegalArgumentException("Số tín chỉ phải lớn hơn 0");
        }
    }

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
        RegistrationMessage msg = GSON.fromJson(json, RegistrationMessage.class);
        if (msg == null) {
            throw new IllegalArgumentException("JSON không hợp lệ");
        }
        return msg;
    }
}
