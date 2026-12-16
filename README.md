# Thông báo đăng ký môn học với RabbitMQ

Bài tập thực hành dùng Java 21 và thư viện RabbitMQ `amqp-client` theo mô hình publish/subscribe.

## Cấu trúc chương trình

Các lớp chính nằm trong gói `com.message.queue.ltd`:

- `RabbitConfig`: Cấu hình kết nối RabbitMQ tại `localhost:5672`, khai báo exchange `course.registration.exchange` kiểu fanout bền vững và các queue bền vững.
- `RegistrationMessage`: Bản tin JSON gồm bốn trường `messageId`, `studentId`, `courseId`, `credits`.
- `RegistrationProducer`: Gửi thông báo đăng ký môn học lên `course.registration.exchange` với cờ persistent và lưu lịch sử để gửi lại thông báo cũ cùng `messageId`.
- `EmailConsumer`: Đọc `email.queue` và in dòng mô phỏng đã gửi email cho sinh viên.
- `TuitionConsumer`: Đọc `tuition.queue`, nhân số tín chỉ với đơn giá 500.000 đồng, cộng dồn học phí theo sinh viên và bỏ qua bản tin có `messageId` đã xử lý.
- `ScheduleConsumer`: Đọc `schedule.queue` và lưu danh sách môn học theo từng sinh viên.
- `CourseStatsConsumer`: Đọc `course.stats.queue` và đếm số sinh viên đăng ký theo từng môn.

Các consumer đều dùng `autoAck = false` và gọi `basicAck` sau khi xử lý xong bản tin. Khi truyền tham số `--shared`, các consumer đọc chung hàng đợi `shared.registration.queue`. Khi truyền `--no-dedup` cho `TuitionConsumer`, chương trình tắt bước kiểm tra `messageId` trùng lặp.

## Cách chạy

Khởi động RabbitMQ bằng Docker:

```powershell
docker compose up -d
```

Chạy kiểm thử đơn vị:

```powershell
.\mvnw.cmd test
```

Mở bốn cửa sổ terminal riêng và chạy lần lượt các chương trình:

```powershell
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.EmailConsumer"
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.TuitionConsumer"
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.ScheduleConsumer"
.\mvnw.cmd -q exec:java "-Dexec.mainClass=com.message.queue.ltd.RegistrationProducer"
```

Phần trả lời và ảnh chụp kết quả cho 5 câu hỏi nằm trong [BAO_CAO.md](BAO_CAO.md).
