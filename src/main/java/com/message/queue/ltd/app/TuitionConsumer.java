package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;
import com.message.queue.ltd.service.TuitionCalculator;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Program 3 (Học phí): Computes tuition (credits * unitPrice) and prints student total.
 * Supports {@code --shared} (Question 2) and {@code --no-dedup} (demonstrates duplicate bug in Question 5).
 */
public class TuitionConsumer {

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        boolean useShared = ConsumerRunner.hasFlag(args, "--shared");
        boolean enableDedup = !ConsumerRunner.hasFlag(args, "--no-dedup");
        String queueName = useShared ? RabbitConfig.SHARED_QUEUE : RabbitConfig.TUITION_QUEUE;

        TuitionCalculator calculator = new TuitionCalculator();
        NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

        System.out.printf("[Học phí] Chế độ chống trùng lặp (dedup): %s | Đơn giá: %s đ/tín chỉ%n",
                enableDedup ? "BẬT" : "TẮT", vndFormat.format(calculator.getUnitPrice()));

        ConsumerRunner.run("Học phí", queueName, msg -> {
            TuitionCalculator.ProcessResult result = calculator.process(msg, enableDedup);
            if (!result.applied()) {
                System.out.printf(
                        "[Học phí] BỎ QUA thông báo trùng lặp [msgId=%s] cho SV %s - Môn %s. Tổng tiền giữ nguyên: %s đ%n",
                        msg.messageId(), msg.studentId(), msg.courseId(), vndFormat.format(result.studentTotal())
                );
                return;
            }

            System.out.printf(
                    "[Học phí] SV %s + Môn %s (%d TC x %s đ = %s đ) -> Tổng tiền: %s đ [msgId=%s]%n",
                    msg.studentId(),
                    msg.courseId(),
                    msg.credits(),
                    vndFormat.format(calculator.getUnitPrice()),
                    vndFormat.format(result.addedAmount()),
                    vndFormat.format(result.studentTotal()),
                    msg.messageId()
            );
        });
    }
}
