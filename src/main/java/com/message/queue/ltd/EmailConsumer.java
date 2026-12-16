package com.message.queue.ltd;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

public class EmailConsumer {

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        String queueName = Arrays.asList(args).contains("--shared")
                ? RabbitConfig.SHARED_QUEUE
                : RabbitConfig.EMAIL_QUEUE;

        try (Connection connection = RabbitConfig.createFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.setupQueue(channel, queueName);
            channel.basicQos(1);
            System.out.println("[Email] Đang chờ thông báo trên queue: " + queueName);

            DeliverCallback callback = (tag, delivery) -> {
                String json = new String(delivery.getBody(), StandardCharsets.UTF_8);
                RegistrationMessage msg = RegistrationMessage.fromJson(json);
                System.out.printf("[Email] Đã gửi email cho SV %s (môn %s, %d TC, id=%s)%n",
                        msg.studentId(), msg.courseId(), msg.credits(), msg.messageId());
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            };

            channel.basicConsume(queueName, false, callback, tag -> {});
            new CountDownLatch(1).await();
        }
    }
}
