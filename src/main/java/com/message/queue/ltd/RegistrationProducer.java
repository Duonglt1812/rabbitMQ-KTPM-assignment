package com.message.queue.ltd;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.MessageProperties;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class RegistrationProducer {

    private static final List<RegistrationMessage> sentMessages = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

        try (Connection connection = RabbitConfig.createFactory().newConnection();
             Channel channel = connection.createChannel()) {

            channel.exchangeDeclare(RabbitConfig.EXCHANGE_NAME, BuiltinExchangeType.FANOUT, true);
            System.out.println("[Đăng ký] Đã kết nối RabbitMQ (exchange: " + RabbitConfig.EXCHANGE_NAME + ")");

            while (true) {
                System.out.println("\n--- ĐĂNG KÝ MÔN HỌC ---");
                System.out.println("1. Đăng ký môn mới");
                System.out.println("2. Gửi lại thông báo cũ");
                System.out.println("3. Đăng ký nhanh 5 môn mẫu");
                System.out.println("0. Thoát");
                System.out.print("Chọn: ");

                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1" -> registerOne(scanner, channel);
                    case "2" -> resendOld(scanner, channel);
                    case "3" -> registerFiveSamples(scanner, channel);
                    case "0" -> {
                        System.out.println("Thoát chương trình.");
                        return;
                    }
                    default -> System.out.println("Chọn từ 0 đến 3.");
                }
            }
        }
    }

    private static void registerOne(Scanner scanner, Channel channel) throws IOException {
        System.out.print("Mã sinh viên: ");
        String studentId = scanner.nextLine().trim();
        System.out.print("Mã môn: ");
        String courseId = scanner.nextLine().trim();
        System.out.print("Số tín chỉ: ");

        int credits;
        try {
            credits = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Số tín chỉ phải là số nguyên.");
            return;
        }

        try {
            RegistrationMessage msg = RegistrationMessage.create(studentId, courseId, credits);
            publish(channel, msg);
            sentMessages.add(msg);
        } catch (IllegalArgumentException e) {
            System.out.println("Lỗi: " + e.getMessage());
        }
    }

    private static void resendOld(Scanner scanner, Channel channel) throws IOException {
        if (sentMessages.isEmpty()) {
            System.out.println("Chưa có thông báo nào để gửi lại.");
            return;
        }

        for (int i = 0; i < sentMessages.size(); i++) {
            RegistrationMessage m = sentMessages.get(i);
            System.out.printf("%d. SV=%s, Môn=%s, TC=%d, id=%s%n",
                    i + 1, m.studentId(), m.courseId(), m.credits(), m.messageId());
        }
        System.out.print("Chọn STT muốn gửi lại: ");

        int idx;
        try {
            idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
        } catch (NumberFormatException e) {
            System.out.println("STT không hợp lệ.");
            return;
        }

        if (idx < 0 || idx >= sentMessages.size()) {
            System.out.println("Không tìm thấy STT.");
            return;
        }

        RegistrationMessage old = sentMessages.get(idx);
        System.out.println("[Đăng ký] Gửi lại thông báo cũ với cùng messageId...");
        publish(channel, old);
    }

    private static void registerFiveSamples(Scanner scanner, Channel channel) throws IOException {
        System.out.print("Mã sinh viên (Enter để dùng SV001): ");
        String studentId = scanner.nextLine().trim();
        if (studentId.isEmpty()) {
            studentId = "SV001";
        }

        Object[][] samples = {
                {"INT3110", 3},
                {"INT3306", 3},
                {"INT2204", 3},
                {"INT2210", 4},
                {"INT3209", 2}
        };

        for (Object[] row : samples) {
            RegistrationMessage msg = RegistrationMessage.create(studentId, (String) row[0], (int) row[1]);
            publish(channel, msg);
            sentMessages.add(msg);
        }
    }

    private static void publish(Channel channel, RegistrationMessage msg) throws IOException {
        byte[] body = msg.toJson().getBytes(StandardCharsets.UTF_8);
        channel.basicPublish(RabbitConfig.EXCHANGE_NAME, "", MessageProperties.PERSISTENT_TEXT_PLAIN, body);
        System.out.printf("[Đăng ký] Đã gửi: SV=%s, Môn=%s, %d TC (id=%s)%n",
                msg.studentId(), msg.courseId(), msg.credits(), msg.messageId());
    }
}
