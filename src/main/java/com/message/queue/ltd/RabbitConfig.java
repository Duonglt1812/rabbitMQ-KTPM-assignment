package com.message.queue.ltd;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.ConnectionFactory;

import java.io.IOException;

public final class RabbitConfig {

    public static final String EXCHANGE_NAME = "course.registration.exchange";

    public static final String EMAIL_QUEUE = "email.queue";
    public static final String TUITION_QUEUE = "tuition.queue";
    public static final String SCHEDULE_QUEUE = "schedule.queue";
    public static final String COURSE_STATS_QUEUE = "course.stats.queue";
    public static final String SHARED_QUEUE = "shared.registration.queue";

    private RabbitConfig() {
    }

    public static ConnectionFactory createFactory() {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(System.getenv().getOrDefault("RABBITMQ_HOST", "localhost"));
        factory.setPort(Integer.parseInt(System.getenv().getOrDefault("RABBITMQ_PORT", "5672")));
        factory.setUsername(System.getenv().getOrDefault("RABBITMQ_USER", "guest"));
        factory.setPassword(System.getenv().getOrDefault("RABBITMQ_PASS", "guest"));
        return factory;
    }

    public static void setupQueue(Channel channel, String queueName) throws IOException {
        channel.exchangeDeclare(EXCHANGE_NAME, BuiltinExchangeType.FANOUT, true);
        channel.queueDeclare(queueName, true, false, false, null);
        channel.queueBind(queueName, EXCHANGE_NAME, "");
    }
}
