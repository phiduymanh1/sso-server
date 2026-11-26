# Tổng quan dự án SSO Server

## Mục tiêu — CONFIRMED

Dự án phục vụ học chuyên sâu Backend/Security và thực hành phát triển SSO Server với sự hỗ trợ của AI. Nền tảng hiện tại là Java và Spring Boot, hướng tới Spring Authorization Server, OAuth2 và OIDC.

## Hiện trạng triển khai

Dự án mới ở giai đoạn khởi tạo, có entry point Spring Boot, cấu hình tên ứng dụng và test khởi tạo context. Sự hiện diện của dependency hoặc test không xác nhận luồng SSO đã hoạt động hay test đã chạy thành công.

Đối chiếu source và cấu hình khi cần thông tin triển khai chính xác; không duy trì danh sách mọi dependency, API hoặc class tại đây.

## Phạm vi, yêu cầu và kiến trúc

CONFIRMED là đã chốt yêu cầu/quyết định, không đồng nghĩa đã triển khai hoặc kiểm chứng. Quy ước trạng thái nằm trong [instructions.md](../ai/instructions.md); chi tiết chính sách bảo mật, ký JWT, token và revocation nằm trong [security.md](../standards/security.md).

### 1. Phạm vi Giai đoạn 1 (MVP) — CONFIRMED

- **Vai trò hệ thống**: Ứng dụng chỉ đóng vai trò **Authorization Server** thuần túy, không có thêm Resource Server hay API quản trị user.
- **Loại client phục vụ**: Hỗ trợ **Confidential Client** và **Public Client**.
- **Grant type và giao thức**: Hỗ trợ `authorization_code`, PKCE `S256`, `refresh_token` và bật `openid` (OIDC).
- **Nguồn người dùng & Lưu trữ**:
  - Lưu trữ **In-Memory** cho user, `RegisteredClient`, `OAuth2Authorization` và `OAuth2AuthorizationConsent`.
  - Mật khẩu user và client secret trong In-Memory phải được hash theo quy chuẩn tại [security.md](../standards/security.md).
- **Định dạng token & Quản lý key**:
  - Access token dạng **self-contained JWT**, ký bằng `RS256` (RSA Asymmetric Key Pair 2048-bit), định danh key bằng `kid` và xác minh chữ ký qua JWKS endpoint; key môi trường Dev lưu local ngoài Git, không sinh lại mỗi lần ứng dụng khởi động (chi tiết tại [security.md](../standards/security.md)).
- **Logout và thu hồi token**:
  - Hiện tại chỉ cần logout để xóa SSO session của hệ thống hiện tại (không xóa phiên ở hệ thống khác) và thu hồi refresh token qua Token Revocation Endpoint (`/oauth2/revoke`).

### 2. Định hướng phát triển giai đoạn sau — PROPOSED

- **Service-to-Service**: Bổ sung loại client Service-to-Service sử dụng grant type `client_credentials`.
- **Lưu trữ Database**: Chuyển user login cùng dữ liệu client, authorization và consent từ In-Memory sang Database.
- **Quản lý key nâng cao**: Triển khai Key Rotation tự động và tích hợp KMS/HSM.
- **Logout & Revocation nâng cao**:
  - Đổi luồng logout để khi đăng xuất tại Authorization Server sẽ tự động thu hồi các refresh token của user.
  - Phát triển Single Logout (đăng xuất một nơi sẽ xóa phiên ở tất cả hệ thống) và blacklist/denylist cả access token.

### 3. Các hạng mục thiết kế còn mở — OPEN

- Cấu trúc package chi tiết và cấu hình client/user mẫu cho môi trường Dev.
- Thời hạn sống (TTL) cụ thể của authorization code, access token, refresh token và cơ chế chống replay chi tiết cho refresh token (xem [security.md](../standards/security.md)).
