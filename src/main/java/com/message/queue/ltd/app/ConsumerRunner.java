package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;
import com.message.queue.ltd.model.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

/**
 * Shared RabbitMQ consumer runner that handles exchange/queue setup, UTF-8 console output,
 * manual acknowledgment, and graceful shutdown.
 */
public final class ConsumerRunner {

    private ConsumerRunner() {
    }

    public static boolean hasFlag(String[] args, String flag) {
        return Arrays.asList(args).contains(flag);
    }

    public static void run(String serviceName, String queueName, Consumer<RegistrationMessage> handler) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        try (Connection connection = RabbitConfig.createConnectionFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.declareExchangeAndQueue(channel, queueName);
            channel.basicQos(1);

            System.out.printf("[%s] Đang lắng nghe trên queue '%s' (exchange: '%s'). Nhấn Ctrl+C để dừng.%n",
                    serviceName, queueName, RabbitConfig.EXCHANGE_NAME);

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String body = new String(delivery.getBody(), StandardCharsets.UTF_8);
                long deliveryTag = delivery.getEnvelope().getDeliveryTag();
                try {
                    RegistrationMessage message = RegistrationMessage.fromJson(body);
                    handler.accept(message);
                    channel.basicAck(deliveryTag, false);
                } catch (Exception ex) {
                    System.err.printf("[%s] Lỗi xử lý message: %s%n", serviceName, ex.getMessage());
                    channel.basicNack(deliveryTag, false, false);
                }
            };

            channel.basicConsume(queueName, false, deliverCallback, consumerTag -> {
            });

            CountDownLatch keepAlive = new CountDownLatch(1);
            Runtime.getRuntime().addShutdownHook(new Thread(keepAlive::countDown));
            keepAlive.await();
        }
    }
}
