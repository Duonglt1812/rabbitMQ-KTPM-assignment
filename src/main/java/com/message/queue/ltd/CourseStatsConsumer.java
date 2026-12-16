package com.message.queue.ltd;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

public class CourseStatsConsumer {

    private final Map<String, Set<String>> enrolledByCourse = new HashMap<>();
    private final Set<String> processedIds = new HashSet<>();

    public synchronized boolean processMessage(RegistrationMessage msg) {
        if (!processedIds.add(msg.messageId())) {
            return false;
        }
        enrolledByCourse
                .computeIfAbsent(msg.courseId(), k -> new LinkedHashSet<>())
                .add(msg.studentId());
        return true;
    }

    public synchronized int getCount(String courseId) {
        Set<String> students = enrolledByCourse.get(courseId);
        return students == null ? 0 : students.size();
    }

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        CourseStatsConsumer app = new CourseStatsConsumer();

        try (Connection connection = RabbitConfig.createFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.setupQueue(channel, RabbitConfig.COURSE_STATS_QUEUE);
            channel.basicQos(1);
            System.out.println("[Thống kê sĩ số] Đang chờ thông báo trên queue: " + RabbitConfig.COURSE_STATS_QUEUE);

            DeliverCallback callback = (tag, delivery) -> {
                String json = new String(delivery.getBody(), StandardCharsets.UTF_8);
                RegistrationMessage msg = RegistrationMessage.fromJson(json);

                boolean applied = app.processMessage(msg);
                int count = app.getCount(msg.courseId());
                if (applied) {
                    System.out.printf("[Thống kê sĩ số] Môn %s thêm SV %s -> Sĩ số: %d (id=%s)%n",
                            msg.courseId(), msg.studentId(), count, msg.messageId());
                } else {
                    System.out.printf("[Thống kê sĩ số] Bỏ qua thông báo trùng id=%s -> Sĩ số %s: %d%n",
                            msg.messageId(), msg.courseId(), count);
                }
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };

            channel.basicConsume(RabbitConfig.COURSE_STATS_QUEUE, false, callback, tag -> {});
            new CountDownLatch(1).await();
        }
    }
}
