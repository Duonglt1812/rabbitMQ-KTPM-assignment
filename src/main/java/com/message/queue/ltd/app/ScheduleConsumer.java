package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;
import com.message.queue.ltd.service.ScheduleManager;

/**
 * Program 4 (Thời khóa biểu): Adds registered courses per student and prints the updated list.
 * Pass {@code --shared} to read from the shared queue for Question 2 experiments.
 */
public class ScheduleConsumer {

    public static void main(String[] args) throws Exception {
        String queueName = ConsumerRunner.hasFlag(args, "--shared")
                ? RabbitConfig.SHARED_QUEUE
                : RabbitConfig.SCHEDULE_QUEUE;

        ScheduleManager manager = new ScheduleManager();

        ConsumerRunner.run("Thời khóa biểu", queueName, msg -> {
            ScheduleManager.AddResult result = manager.addCourse(msg);
            if (!result.applied()) {
                System.out.printf(
                        "[Thời khóa biểu] BỎ QUA thông báo trùng lặp [msgId=%s] cho SV %s. Danh sách môn: %s%n",
                        msg.messageId(), msg.studentId(), result.courses()
                );
                return;
            }

            System.out.printf(
                    "[Thời khóa biểu] Đã thêm môn %s cho SV %s -> Danh sách môn: %s [msgId=%s]%n",
                    msg.courseId(), msg.studentId(), result.courses(), msg.messageId()
            );
        });
    }
}
