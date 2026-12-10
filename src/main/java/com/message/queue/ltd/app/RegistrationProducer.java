package com.message.queue.ltd.app;

import com.message.queue.ltd.config.RabbitConfig;
import com.message.queue.ltd.model.RegistrationMessage;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.MessageProperties;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Program 1 (Đăng ký): Publishes persistent course registration events to the fanout exchange
 * and supports re-sending previously sent notifications with the exact same messageId.
 */
public class RegistrationProducer {

    private static final List<RegistrationMessage> SENT_HISTORY = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        try (Connection connection = RabbitConfig.createConnectionFactory().newConnection();
             Channel channel = connection.createChannel()) {

            RabbitConfig.declareExchange(channel);
            System.out.printf("[Đăng ký] Đã kết nối RabbitMQ. Exchange: '%s'%n", RabbitConfig.EXCHANGE_NAME);

            while (true) {
                printMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> handleNewRegistration(scanner, channel);
                    case "2" -> handleResendOld(scanner, channel);
                    case "3" -> handleSendFiveSampleCourses(scanner, channel);
                    case "0" -> {
                        System.out.println("[Đăng ký] Đã thoát.");
                        return;
                    }
                    default -> System.out.println("Lựa chọn không hợp lệ. Vui lòng chọn 0-3.");
                }
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== CHƯƠNG TRÌNH ĐĂNG KÝ MÔN HỌC ===");
        System.out.println("1. Đăng ký môn học mới");
        System.out.println("2. Gửi lại thông báo cũ (giữ nguyên messageId)");
        System.out.println("3. Gửi nhanh 5 môn mẫu (hỗ trợ test Câu 3)");
        System.out.println("0. Thoát");
        System.out.print("Chọn chức năng: ");
    }

    private static void handleNewRegistration(Scanner scanner, Channel channel) throws IOException {
        System.out.print("Nhập mã sinh viên (vd: SV001): ");
        String studentId = scanner.nextLine().trim();
        System.out.print("Nhập mã môn (vd: INT3306): ");
        String courseId = scanner.nextLine().trim();
        System.out.print("Nhập số tín chỉ (vd: 3): ");

        int credits;
        try {
            credits = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException ex) {
            System.out.println("Số tín chỉ phải là số nguyên dương.");
            return;
        }

        try {
            RegistrationMessage msg = RegistrationMessage.create(studentId, courseId, credits);
            publishMessage(channel, msg);
            SENT_HISTORY.add(msg);
        } catch (IllegalArgumentException ex) {
            System.out.println("Dữ liệu không hợp lệ: " + ex.getMessage());
        }
    }

    private static void handleResendOld(Scanner scanner, Channel channel) throws IOException {
        if (SENT_HISTORY.isEmpty()) {
            System.out.println("Chưa có thông báo nào được gửi trong phiên này.");
            return;
        }

        System.out.println("\n--- Danh sách thông báo đã gửi ---");
        for (int i = 0; i < SENT_HISTORY.size(); i++) {
            RegistrationMessage m = SENT_HISTORY.get(i);
            System.out.printf("%d. SV=%s | Môn=%s | TC=%d | msgId=%s%n",
                    i + 1, m.studentId(), m.courseId(), m.credits(), m.messageId());
        }
        System.out.print("Chọn số thứ tự cần gửi lại: ");

        int index;
        try {
            index = Integer.parseInt(scanner.nextLine().trim()) - 1;
        } catch (NumberFormatException ex) {
            System.out.println("Vui lòng nhập số hợp lệ.");
            return;
        }

        if (index < 0 || index >= SENT_HISTORY.size()) {
            System.out.println("Số thứ tự không tồn tại.");
            return;
        }

        RegistrationMessage oldMsg = SENT_HISTORY.get(index);
        System.out.println("[Đăng ký] Đang gửi lại thông báo cũ (y nguyên messageId)...");
        publishMessage(channel, oldMsg);
    }

    private static void handleSendFiveSampleCourses(Scanner scanner, Channel channel) throws IOException {
        System.out.print("Nhập mã sinh viên cho 5 môn mẫu (mặc định SV001): ");
        String studentId = scanner.nextLine().trim();
        if (studentId.isEmpty()) {
            studentId = "SV001";
        }

        String[][] samples = {
                {"CS101", "3"},
                {"CS102", "4"},
                {"CS201", "3"},
                {"CS202", "2"},
                {"CS301", "3"}
        };

        for (String[] sample : samples) {
            RegistrationMessage msg = RegistrationMessage.create(
                    studentId, sample[0], Integer.parseInt(sample[1]));
            publishMessage(channel, msg);
            SENT_HISTORY.add(msg);
        }
    }

    private static void publishMessage(Channel channel, RegistrationMessage msg) throws IOException {
        byte[] payload = msg.toJson().getBytes(StandardCharsets.UTF_8);
        channel.basicPublish(
                RabbitConfig.EXCHANGE_NAME,
                "",
                MessageProperties.PERSISTENT_TEXT_PLAIN,
                payload
        );
        System.out.printf("[Đăng ký] Đã gửi thông báo: SV=%s, Môn=%s, TC=%d, msgId=%s%n",
                msg.studentId(), msg.courseId(), msg.credits(), msg.messageId());
    }
}
