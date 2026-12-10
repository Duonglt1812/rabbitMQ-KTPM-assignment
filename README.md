# Bài tập Thực hành RabbitMQ: Thông báo Đăng ký môn học

Dự án Java 21 (Maven) cài đặt mô hình **Publish / Subscribe** bằng **RabbitMQ** (`com.rabbitmq:amqp-client`) cho bài toán thông báo đăng ký môn học, phục vụ trả lời đầy đủ 5 câu hỏi kiến trúc phần mềm.

---

## 1. Kiến trúc hệ thống

- **Exchange**: `course.registration.exchange` (kiểu `FANOUT`, `durable = true`).
- **Queues** (đều khai báo `durable = true`, bind vào `course.registration.exchange` với routing key `""`):
  - `email.queue` → `EmailConsumer` (Chương trình 2: Email)
  - `tuition.queue` → `TuitionConsumer` (Chương trình 3: Học phí)
  - `schedule.queue` → `ScheduleConsumer` (Chương trình 4: Thời khóa biểu)
  - `course.stats.queue` → `CourseStatsConsumer` (Chương trình 5: Thống kê sĩ số từng môn — cho Câu 4)
  - `shared.registration.queue` → Hàng đợi dùng chung khi chạy các consumer với cờ `--shared` (cho Câu 2)
- **Định dạng thông báo (`RegistrationMessage`)**: JSON gồm 4 trường: `messageId` (UUID), `studentId` (mã SV), `courseId` (mã môn), `credits` (số tín chỉ). Gửi kèm `MessageProperties.PERSISTENT_TEXT_PLAIN` (`deliveryMode = 2`).
- **Cơ chế Ack & Idempotency**: Tất cả consumer dùng **Manual Ack** (`autoAck = false`, gọi `channel.basicAck` sau khi xử lý xong) và lưu `Set<String> processedMessageIds` để chống xử lý trùng lặp theo `messageId`.

---

## 2. Cấu trúc thư mục chính

- `docker-compose.yml`: Khởi chạy RabbitMQ (`rabbitmq:3-management`, cổng AMQP `5672`, Web UI `15672`, tài khoản `guest` / `guest`).
- `src/main/java/com/message/queue/ltd/config/RabbitConfig.java`: Cấu hình kết nối và khai báo Exchange/Queue.
- `src/main/java/com/message/queue/ltd/model/RegistrationMessage.java`: Mô hình dữ liệu thông báo & JSON serialization.
- `src/main/java/com/message/queue/ltd/service/`: Logic nghiệp vụ (`TuitionCalculator`, `ScheduleManager`, `CourseStatsManager`).
- `src/main/java/com/message/queue/ltd/app/`:
  - `RegistrationProducer.java` (Đăng ký)
  - `EmailConsumer.java` (Email)
  - `TuitionConsumer.java` (Học phí)
  - `ScheduleConsumer.java` (Thời khóa biểu)
  - `CourseStatsConsumer.java` (Thống kê sĩ số từng môn)

---

## 3. Hướng dẫn chạy chương trình

### Bước 1: Khởi động RabbitMQ bằng Docker
```powershell
docker compose up -d
```
Có thể xem RabbitMQ Management UI tại: `http://localhost:15672` (user/pass: `guest` / `guest`).

### Bước 2: Biên dịch dự án và chạy Unit Test
```powershell
.\mvnw.cmd test
```

### Bước 3: Mở các cửa sổ Terminal riêng biệt để chạy từng chương trình

- **Terminal 1 — Email:**
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.EmailConsumer"
  ```
- **Terminal 2 — Học phí:**
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.TuitionConsumer"
  ```
- **Terminal 3 — Thời khóa biểu:**
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.ScheduleConsumer"
  ```
- **Terminal 4 — Đăng ký (Producer):**
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.RegistrationProducer"
  ```

> **Lưu ý khi chạy trên Windows PowerShell:** Nếu cần hiển thị tiếng Việt có dấu chuẩn UTF-8 trong console, có thể chạy trước lệnh `[Console]::OutputEncoding = [System.Text.Encoding]::UTF8`.

---

## 4. Hướng dẫn thực nghiệm & Trả lời 5 câu hỏi

### Câu 1: Đăng ký 1 môn — Email, Học phí, Thời khóa biểu có đều nhận được thông báo không?
- **Cách thử nghiệm:** Mở đủ 4 terminal ở Bước 3, chọn chức năng `1` ở `RegistrationProducer` để đăng ký 1 môn (ví dụ `SV001`, `INT3306`, `3` tín chỉ).
- **Kết quả & Trả lời:** **Có**, cả 3 chương trình đều nhận được thông báo đồng thời. Vì `RegistrationProducer` gửi message lên **Fanout Exchange** (`course.registration.exchange`), exchange này sao chép và đẩy bản sao message vào cả 3 hàng đợi riêng biệt (`email.queue`, `tuition.queue`, `schedule.queue`).

### Câu 2: Nếu cả 3 chương trình cùng đọc một hàng đợi thì chuyện gì xảy ra? Vì sao?
- **Cách thử nghiệm:** Dừng 3 consumer, chạy lại cả 3 với cờ `--shared`:
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.EmailConsumer" "-Dexec.args=--shared"
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.TuitionConsumer" "-Dexec.args=--shared"
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.ScheduleConsumer" "-Dexec.args=--shared"
  ```
  Sau đó đăng ký 3–5 môn.
- **Kết quả & Trả lời:** Mỗi thông báo chỉ được **duy nhất 1 trong 3 chương trình** nhận (lần lượt chia đều theo cơ chế **Round-Robin / Competing Consumers**). Vì trong một queue của RabbitMQ, mỗi message chỉ được giao cho một consumer xử lý và xóa khỏi queue sau khi được `ack` — dẫn đến thiếu nghiệp vụ (nhận email nhưng không tính học phí hoặc không cập nhật thời khóa biểu).

### Câu 3: Tắt Học phí, đăng ký 5 môn rồi bật lại — Học phí có nhận đủ 5 không? Nếu mất thì sửa thế nào?
- **Cách thử nghiệm:**
  1. Đảm bảo `TuitionConsumer` đã chạy ít nhất 1 lần trước đó để queue `tuition.queue` được tạo và bind vào exchange.
  2. Tắt `TuitionConsumer` (`Ctrl+C`).
  3. Tại `RegistrationProducer`, chọn chức năng `3` (gửi nhanh 5 môn mẫu).
  4. Bật lại `TuitionConsumer` (và có thể thử khởi động lại container RabbitMQ giữa bước 3 và 4 nếu muốn kiểm chứng trường hợp restart broker).
- **Kết quả & Trả lời:** Học phí **nhận đủ cả 5 thông báo** sau khi bật lại. Lý do:
  1. Queue `tuition.queue` được khai báo **`durable = true`** nên tồn tại kể cả khi consumer tắt hoặc RabbitMQ khởi động lại.
  2. Message được publish với **`MessageProperties.PERSISTENT_TEXT_PLAIN` (`deliveryMode = 2`)** nên được ghi xuống đĩa của RabbitMQ.
  3. Consumer dùng **Manual Ack** (`autoAck = false`), chỉ xóa message khỏi queue sau khi xử lý xong.
  *(Nếu dùng `autoDelete = true`, queue non-durable, hoặc message non-persistent thì dữ liệu sẽ bị mất khi tắt consumer/restart broker).*

### Câu 4: Muốn thêm chương trình Thống kê sĩ số từng môn, có phải sửa chương trình Đăng ký không?
- **Cách thử nghiệm:** Giữ nguyên `RegistrationProducer` đang chạy (không sửa code, không khởi động lại), mở thêm Terminal 5 và chạy:
  ```powershell
  .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.CourseStatsConsumer"
  ```
  Đăng ký thêm môn học ở `RegistrationProducer`.
- **Kết quả & Trả lời:** **Không cần sửa** chương trình `RegistrationProducer`. Vì theo kiến trúc **Publish/Subscribe (Fanout Exchange)**, Producer chỉ biết gửi sự kiện lên `course.registration.exchange` và hoàn toàn tách rời (decoupled) khỏi các Consumer. Chỉ cần tạo consumer mới khai báo queue `course.stats.queue` và bind vào exchange là nhận được thông báo ngay.

### Câu 5: Một thông báo bị gửi 2 lần — học phí có bị cộng 2 lần không? Sửa thế nào?
- **Cách thử nghiệm:**
  1. **Tái hiện lỗi:** Chạy `TuitionConsumer` với cờ `--no-dedup`:
     ```powershell
     .\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.app.TuitionConsumer" "-Dexec.args=--no-dedup"
     ```
     Ở `RegistrationProducer`, đăng ký 1 môn rồi chọn chức năng `2` (Gửi lại thông báo cũ). Quan sát thấy tổng học phí bị **cộng gấp đôi**.
  2. **Kiểm chứng cách sửa:** Chạy lại `TuitionConsumer` ở chế độ mặc định (không có `--no-dedup`), đăng ký 1 môn rồi chọn chức năng `2` gửi lại đúng thông báo đó.
- **Kết quả & Trả lời:**
  - Nếu không xử lý chống trùng lặp, học phí **sẽ bị cộng 2 lần** vì RabbitMQ đảm bảo giao hàng ít nhất một lần (*at-least-once delivery*).
  - **Cách sửa (Idempotent Consumer):** Mỗi thông báo mang một **`messageId` duy nhất** (UUID). `TuitionCalculator` lưu tập các `messageId` đã xử lý (`Set<String> processedMessageIds`, hoặc bảng trong DB với khóa chính `message_id` trong thực tế); khi nhận lại thông báo có `messageId` đã tồn tại, hệ thống bỏ qua không cộng tiền nữa và vẫn gửi `basicAck`.
