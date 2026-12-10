package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;

/**
 * Program 2 (Email): Simulates sending a confirmation email on course registration.
 * Pass {@code --shared} to read from the shared queue for Question 2 experiments.
 */
public class EmailConsumer {

    public static void main(String[] args) throws Exception {
        String queueName = ConsumerRunner.hasFlag(args, "--shared")
                ? RabbitConfig.SHARED_QUEUE
                : RabbitConfig.EMAIL_QUEUE;

        ConsumerRunner.run("Email", queueName, msg -> System.out.printf(
                "[Email] Đã gửi email cho SV %s - Môn %s (%d tín chỉ) [msgId=%s]%n",
                msg.studentId(), msg.courseId(), msg.credits(), msg.messageId()
        ));
    }
}
