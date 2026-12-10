package com.message.queue.ltd.service;

import com.message.queue.ltd.model.RegistrationMessage;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Pure business logic for calculating student tuition with optional messageId deduplication.
 */
public class TuitionCalculator {

    public static final long DEFAULT_UNIT_PRICE = 500_000L;

    private final long unitPrice;
    private final Map<String, Long> studentTotals = new HashMap<>();
    private final Set<String> processedMessageIds = new HashSet<>();

    public TuitionCalculator() {
        this(DEFAULT_UNIT_PRICE);
    }

    public TuitionCalculator(long unitPrice) {
        if (unitPrice <= 0) {
            throw new IllegalArgumentException("unitPrice must be positive");
        }
        this.unitPrice = unitPrice;
    }

    /**
     * Result of processing a registration message for tuition.
     */
    public record ProcessResult(boolean applied, long addedAmount, long studentTotal) {
    }

    /**
     * Processes a registration event, adding {@code credits * unitPrice} to the student's total.
     * When {@code enableDedup} is true, duplicate messageIds are ignored so tuition is not double-counted.
     */
    public synchronized ProcessResult process(RegistrationMessage message, boolean enableDedup) {
        if (enableDedup && processedMessageIds.contains(message.messageId())) {
            long currentTotal = studentTotals.getOrDefault(message.studentId(), 0L);
            return new ProcessResult(false, 0L, currentTotal);
        }

        long fee = message.credits() * unitPrice;
        long newTotal = studentTotals.getOrDefault(message.studentId(), 0L) + fee;
        studentTotals.put(message.studentId(), newTotal);
        processedMessageIds.add(message.messageId());
        return new ProcessResult(true, fee, newTotal);
    }

    public synchronized long getTotalForStudent(String studentId) {
        return studentTotals.getOrDefault(studentId, 0L);
    }

    public long getUnitPrice() {
        return unitPrice;
    }
}
