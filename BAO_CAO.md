# Báo cáo bài tập RabbitMQ

## Câu 1. Đăng ký 1 môn thì Email, Học phí, Thời khóa biểu có đều nhận được thông báo không?

Có, cả ba chương trình đều nhận được cùng một thông báo. `RegistrationProducer` gửi bản tin lên fanout exchange `course.registration.exchange` nên RabbitMQ sao chép bản tin đó sang cả ba hàng đợi riêng là `email.queue`, `tuition.queue` và `schedule.queue`. Trong ảnh thử nghiệm với sinh viên `SV001` và môn `INT3110` 3 tín chỉ, cả ba consumer đều in ra cùng một `messageId` là `451d7f1b-38d3-4794-aeca-ddbb294b9ffd`.

![Kết quả câu 1](screenshots/cau1.png)

## Câu 2. Nếu cả 3 chương trình cùng đọc một hàng đợi thì chuyện gì xảy ra? Vì sao?

Mỗi thông báo chỉ đi vào đúng một trong ba chương trình theo thứ tự xoay vòng round-robin. Trong RabbitMQ, nhiều consumer cùng lắng nghe một queue sẽ cạnh tranh nhận việc nên bản tin được chia đều thay vì sao chép cho tất cả, và queue xóa bản tin ngay khi consumer nhận được nó gọi `basicAck`. Khi chạy cả ba consumer với tham số `--shared` trên `shared.registration.queue` và gửi 3 môn `INT3110`, `INT3306`, `INT2204`, mỗi chương trình chỉ nhận 1 môn nên thiếu email, thiếu học phí hoặc thiếu lịch học cho hai môn còn lại.

![Kết quả câu 2](screenshots/cau2.png)

## Câu 3. Tắt Học phí, đăng ký 5 môn rồi bật lại thì Học phí có nhận đủ 5 không? Nếu mất thì sửa thế nào?

`TuitionConsumer` nhận đủ cả 5 thông báo sau khi bật lại, tính đúng tổng 15 tín chỉ thành 7.500.000 đồng. Kết quả này giữ được vì `tuition.queue` khai báo `durable = true`, bản tin gửi kèm cờ persistent `MessageProperties.PERSISTENT_TEXT_PLAIN`, và consumer dùng ack thủ công nên bản tin vẫn nằm trên đĩa trong lúc `TuitionConsumer` tắt. Nếu trước đó làm mất bản tin khi tắt consumer hoặc khởi động lại RabbitMQ, cần sửa cả ba chỗ là bật `durable = true` khi khai báo exchange và queue, đặt `deliveryMode = 2` lúc gửi bản tin, và tắt `autoAck` để chỉ gửi `basicAck` sau khi xử lý xong.

![Kết quả câu 3](screenshots/cau3.png)

## Câu 4. Muốn thêm chương trình Thống kê sĩ số từng môn thì có phải sửa chương trình Đăng ký không?

Không cần sửa `RegistrationProducer`. Chương trình gửi chỉ biết đẩy sự kiện lên `course.registration.exchange`, còn chương trình mới `CourseStatsConsumer` chỉ cần tự khai báo hàng đợi `course.stats.queue` và bind vào `course.registration.exchange`. Khi đăng ký `SV001` và `SV002` vào môn `INT3110`, `CourseStatsConsumer` cập nhật sĩ số lên 1 rồi 2 trong khi mã nguồn `RegistrationProducer` giữ nguyên.

![Kết quả câu 4](screenshots/cau4.png)

## Câu 5. Một thông báo bị gửi 2 lần thì học phí có bị cộng 2 lần không? Sửa thế nào?

Nếu consumer không kiểm tra trùng lặp, học phí bị cộng 2 lần vì RabbitMQ và cơ chế gửi lại có thể giao cùng một bản tin nhiều hơn một lần. Khi chạy `TuitionConsumer` với cờ `--no-dedup` và chọn mục gửi lại thông báo cũ trong `RegistrationProducer`, tổng tiền của `SV001` cho môn `INT3110` tăng từ 1.500.000 đồng lên 3.000.000 đồng dù hai lần đều mang `messageId` là `15ed378e-0808-40a1-ad98-d31088227307`.

![Lỗi cộng trùng ở câu 5](screenshots/cau5_loi.png)

Để sửa, mỗi thông báo mang một `messageId` duy nhất do UUID sinh ra lúc tạo, và `TuitionConsumer` lưu các `messageId` đã xử lý vào tập `processedIds`. Khi nhận lại bản tin có `messageId` trùng là `f480340d-85bc-463e-b201-d28fc55d9759`, `TuitionConsumer` bỏ qua phần cộng tiền, giữ nguyên tổng 1.500.000 đồng và vẫn gọi `basicAck` để xóa bản tin khỏi hàng đợi.

![Kết quả sau khi sửa câu 5](screenshots/cau5_sua.png)
