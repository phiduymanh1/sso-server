# Tổng quan dự án SSO Server

## Mục tiêu — CONFIRMED

Dự án phục vụ học chuyên sâu Backend/Security và thực hành phát triển SSO Server với sự hỗ trợ của AI. Nền tảng hiện tại là Java và Spring Boot, hướng tới Spring Authorization Server, OAuth2 và OIDC.

## Hiện trạng triển khai

Dự án mới ở giai đoạn khởi tạo, có entry point Spring Boot, cấu hình tên ứng dụng và test khởi tạo context. Sự hiện diện của dependency hoặc test không xác nhận luồng SSO đã hoạt động hay test đã chạy thành công.

Đối chiếu source và cấu hình khi cần thông tin triển khai chính xác; không duy trì danh sách mọi dependency, API hoặc class tại đây.

## Phạm vi, yêu cầu và kiến trúc — OPEN

Chưa có spec hoàn chỉnh. Chưa xác định phạm vi chức năng, loại client, nguồn người dùng, persistence, chính sách token, phạm vi logout hoặc môi trường triển khai. Chưa chốt kiến trúc chi tiết.

Làm rõ spec trước khi quyết định thiết kế. AI không tự chọn database, cơ chế token, package structure chi tiết hoặc thêm vai trò OAuth2/OIDC để lấp chỗ chưa xác định.

Các phương án được thảo luận sau này phải ghi PROPOSED cho đến khi developer xác nhận. CONFIRMED là đã chốt yêu cầu/quyết định, không đồng nghĩa đã triển khai hoặc kiểm chứng. Quy ước trạng thái nằm trong [instructions.md](../ai/instructions.md); các lựa chọn bảo mật còn mở nằm trong [security.md](../standards/security.md).
