package com.message.queue.ltd;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

public class TuitionConsumer {

    public static final long UNIT_PRICE = 500_000L;

    private final boolean dedupEnabled;
    private final Map<String, Long> totals = new HashMap<>();
    private final Set<String> processedIds = new HashSet<>();

    public TuitionConsumer(boolean dedupEnabled) {
        this.dedupEnabled = dedupEnabled;
    }

    public synchronized boolean processMessage(RegistrationMessage msg) {
        if (dedupEnabled && processedIds.contains(msg.messageId())) {
            return false;
        }
        long fee = msg.credits() * UNIT_PRICE;
        long updated = totals.getOrDefault(msg.studentId(), 0L) + fee;
        totals.put(msg.studentId(), updated);
        processedIds.add(msg.messageId());
        return true;
    }

    public synchronized long getTotal(String studentId) {
        return totals.getOrDefault(studentId, 0L);
    }

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        boolean shared = Arrays.asList(args).contains("--shared");
        boolean dedup = !Arrays.asList(args).contains("--no-dedup");
        String queueName = shared ? RabbitConfig.SHARED_QUEUE : RabbitConfig.TUITION_QUEUE;

        TuitionConsumer app = new TuitionConsumer(dedup);
        NumberFormat vnd = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));

        try (Connection connection = RabbitConfig.createFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.setupQueue(channel, queueName);
            channel.basicQos(1);
            System.out.printf("[Học phí] Queue: %s | Chống trùng lặp: %s | Đơn giá: %s đ/TC%n",
                    queueName, dedup ? "BẬT" : "TẮT", vnd.format(UNIT_PRICE));

            DeliverCallback callback = (tag, delivery) -> {
                String json = new String(delivery.getBody(), StandardCharsets.UTF_8);
                RegistrationMessage msg = RegistrationMessage.fromJson(json);

                boolean applied = app.processMessage(msg);
                long total = app.getTotal(msg.studentId());
                if (applied) {
                    long added = msg.credits() * UNIT_PRICE;
                    System.out.printf("[Học phí] SV %s + %s (%d TC = %s đ) -> Tổng: %s đ (id=%s)%n",
                            msg.studentId(), msg.courseId(), msg.credits(),
                            vnd.format(added), vnd.format(total), msg.messageId());
                } else {
                    System.out.printf("[Học phí] Bỏ qua thông báo trùng id=%s (SV %s). Tổng giữ nguyên: %s đ%n",
                            msg.messageId(), msg.studentId(), vnd.format(total));
                }
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };

            channel.basicConsume(queueName, false, callback, tag -> {});
            new CountDownLatch(1).await();
        }
    }
}
