package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;
import com.message.queue.ltd.service.CourseStatsManager;

/**
 * Program 5 (Thống kê sĩ số từng môn): Added for Question 4 without modifying RegistrationProducer.
 */
public class CourseStatsConsumer {

    public static void main(String[] args) throws Exception {
        CourseStatsManager statsManager = new CourseStatsManager();

        ConsumerRunner.run("Thống kê sĩ số", RabbitConfig.COURSE_STATS_QUEUE, msg -> {
            CourseStatsManager.StatsResult result = statsManager.recordEnrollment(msg);
            if (!result.applied()) {
                System.out.printf(
                        "[Thống kê sĩ số] BỎ QUA thông báo trùng lặp [msgId=%s] cho môn %s (Sĩ số hiện tại: %d)%n",
                        msg.messageId(), msg.courseId(), result.enrolledCount()
                );
                return;
            }

            System.out.printf(
                    "[Thống kê sĩ số] Môn %s có thêm SV %s -> Sĩ số hiện tại: %d [msgId=%s]%n",
                    msg.courseId(), msg.studentId(), result.enrolledCount(), msg.messageId()
            );
        });
    }
}
