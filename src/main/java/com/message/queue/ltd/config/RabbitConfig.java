package com.message.queue.ltd.config;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;

import java.io.IOException;

/**
 * Shared RabbitMQ topology constants and connection helpers for all programs.
 */
public final class RabbitConfig {

    public static final String EXCHANGE_NAME = "course.registration.exchange";

    public static final String EMAIL_QUEUE = "email.queue";
    public static final String TUITION_QUEUE = "tuition.queue";
    public static final String SCHEDULE_QUEUE = "schedule.queue";
    public static final String COURSE_STATS_QUEUE = "course.stats.queue";
    public static final String SHARED_QUEUE = "shared.registration.queue";

    private RabbitConfig() {
    }

    /**
     * Builds a ConnectionFactory using RABBITMQ_HOST/PORT/USER/PASS env vars when present,
     * falling back to standard local Docker defaults.
     */
    public static ConnectionFactory createConnectionFactory() {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(envOrDefault("RABBITMQ_HOST", "localhost"));
        factory.setPort(Integer.parseInt(envOrDefault("RABBITMQ_PORT", "5672")));
        factory.setUsername(envOrDefault("RABBITMQ_USER", "guest"));
        factory.setPassword(envOrDefault("RABBITMQ_PASS", "guest"));
        return factory;
    }

    /**
     * Declares the durable fanout exchange so producers can publish even before consumers exist.
     */
    public static void declareExchange(Channel channel) throws IOException {
        channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.FANOUT, true);
    }

    /**
     * Declares the durable fanout exchange, a durable queue, and binds them together.
     */
    public static void declareExchangeAndQueue(Channel channel, String queueName) throws IOException {
        declareExchange(channel);
        channel.queueDeclare(queueName, true, false, false, null);
        channel.queueBind(queueName, EXCHANGE_NAME, "");
    }

    private static String envOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
