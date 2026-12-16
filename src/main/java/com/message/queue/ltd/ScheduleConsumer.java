package com.message.queue.ltd;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

public class ScheduleConsumer {

    private final Map<String, List<String>> schedules = new HashMap<>();
    private final Set<String> processedIds = new HashSet<>();

    public synchronized boolean processMessage(RegistrationMessage msg) {
        if (!processedIds.add(msg.messageId())) {
            return false;
        }
        List<String> courses = schedules.computeIfAbsent(msg.studentId(), k -> new ArrayList<>());
        if (!courses.contains(msg.courseId())) {
            courses.add(msg.courseId());
        }
        return true;
    }

    public synchronized List<String> getCourses(String studentId) {
        List<String> courses = schedules.get(studentId);
        return courses == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(courses));
    }

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        String queueName = Arrays.asList(args).contains("--shared")
                ? RabbitConfig.SHARED_QUEUE
                : RabbitConfig.SCHEDULE_QUEUE;

        ScheduleConsumer app = new ScheduleConsumer();

        try (Connection connection = RabbitConfig.createFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.setupQueue(channel, queueName);
            channel.basicQos(1);
            System.out.println("[Thời khóa biểu] Đang chờ thông báo trên queue: " + queueName);

            DeliverCallback callback = (tag, delivery) -> {
                String json = new String(delivery.getBody(), StandardCharsets.UTF_8);
                RegistrationMessage msg = RegistrationMessage.fromJson(json);

                boolean applied = app.processMessage(msg);
                List<String> courses = app.getCourses(msg.studentId());
                if (applied) {
                    System.out.printf("[Thời khóa biểu] SV %s thêm %s -> Danh sách: %s (id=%s)%n",
                            msg.studentId(), msg.courseId(), courses, msg.messageId());
                } else {
                    System.out.printf("[Thời khóa biểu] Bỏ qua thông báo trùng id=%s -> Danh sách: %s%n",
                            msg.messageId(), courses);
                }
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };

            channel.basicConsume(queueName, false, callback, tag -> {});
            new CountDownLatch(1).await();
        }
    }
}
