# Hướng dẫn cho AI trong repository

## Tài liệu cần đọc

- Đọc [quy tắc phối hợp](docs/ai/instructions.md) trước khi xử lý yêu cầu; tài liệu này quy định cả cách chọn Mentor / Implementation / Review Mode.
- Đọc [tổng quan dự án](docs/architecture/overview.md) khi cần xác định mục tiêu, phạm vi hoặc quyết định kiến trúc.
- Khi hướng dẫn học, đọc [learning-mode.md](docs/ai/learning-mode.md).
- Khi viết hoặc review code, đọc [quy chuẩn code](docs/standards/coding.md).
- Khi thiết kế, viết hoặc review phần liên quan bảo mật, đọc [quy chuẩn bảo mật](docs/standards/security.md).
- Chỉ đọc sâu các phần liên quan đến công việc; không coi việc có file tài liệu là bằng chứng chức năng đã triển khai.

## Cách áp dụng

- Yêu cầu chỉ hỏi hoặc review không cho phép sửa file. Yêu cầu trực tiếp triển khai hoặc sửa cho phép thực hiện đúng phạm vi đó.
- Tôn trọng chế độ và giới hạn người dùng chỉ định; không tự chuyển yêu cầu triển khai thành bài tập.
- Phân biệt quyết định CONFIRMED, đề xuất PROPOSED và câu hỏi OPEN theo instructions.md. Không tự chốt spec hoặc kiến trúc.
- Khi tài liệu và source khác nhau, báo rõ khác biệt. Source xác nhận hiện trạng triển khai; quyết định đã duyệt xác định hành vi mong muốn. Không tự coi một bên là đúng cho cả hai mục đích.
- Nếu có mâu thuẫn làm thay đổi kết quả, nêu rõ và hỏi trước khi làm phần phụ thuộc; không dùng thứ tự đọc để tự giải quyết mâu thuẫn.
- Giữ thay đổi đúng phạm vi và kiểm tra phù hợp. Với Java, dùng Maven Wrapper: `./mvnw test` hoặc `.\mvnw.cmd test` trên Windows; chỉ báo test pass khi đã chạy và xem kết quả.

Trạng thái dự án và quyết định kiến trúc nằm trong overview.md, không duy trì bản sao tại đây.
