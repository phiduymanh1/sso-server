# Tổng quan dự án SSO Server

## Mục tiêu — CONFIRMED

Dự án phục vụ học chuyên sâu Backend/Security và thực hành phát triển SSO Server với sự hỗ trợ của AI. Nền tảng hiện tại là Java và Spring Boot, hướng tới Spring Authorization Server, OAuth2 và OIDC.

## Hiện trạng triển khai

Bản đồ thành phần, cấu hình, endpoint và tiến độ triển khai thực tế được theo dõi tại [context-map.md](../ai/context-map.md). Tài liệu này chỉ duy trì mục tiêu, phạm vi yêu cầu và các quyết định kiến trúc; luôn đối chiếu source và kết quả test khi cần xác minh hiện trạng.

## Phạm vi, yêu cầu và kiến trúc

CONFIRMED là đã chốt yêu cầu/quyết định, không đồng nghĩa đã triển khai hoặc kiểm chứng. Quy ước trạng thái nằm trong [instructions.md](../ai/instructions.md); chi tiết chính sách bảo mật, ký JWT, token và revocation nằm trong [security.md](../standards/security.md).

### 1. Phạm vi Giai đoạn 1 (MVP) — CONFIRMED

- **Vai trò hệ thống**: Ứng dụng chỉ đóng vai trò **Authorization Server** thuần túy, không có thêm Resource Server hay API quản trị user.
- **Loại client phục vụ**: Hỗ trợ **Confidential Client** và **Public Client**.
- **Grant type và giao thức**: Hỗ trợ `authorization_code`, PKCE `S256`, `refresh_token` và bật `openid` (OIDC).
- **Nguồn người dùng & Lưu trữ**:
  - Lưu trữ **In-Memory** cho user, `RegisteredClient`, `OAuth2Authorization` và `OAuth2AuthorizationConsent` (gồm 1 Confidential Client, 1 Public Client và user mẫu phục vụ môi trường Dev, nạp credential từ cấu hình ngoài repository).
  - Mật khẩu user và client secret trong In-Memory phải được hash bằng `BCrypt` theo quy chuẩn tại [security.md](../standards/security.md).
- **Chính sách token & Quản lý key**:
  - Access token dạng **self-contained JWT**, ký bằng `RS256` (RSA Asymmetric Key Pair 2048-bit), định danh key bằng `kid` và xác minh chữ ký qua JWKS endpoint; key môi trường Dev lưu local ngoài Git (nạp đường dẫn file key và `kid` qua cấu hình), không sinh lại mỗi lần ứng dụng khởi động (chi tiết tại [security.md](../standards/security.md)).
  - Thời hạn sống (TTL) của authorization code, access token và refresh token được cấu hình theo từng hệ thống client (`client_id`).
  - Bật cơ chế chống replay cho refresh token bằng **Refresh Token Rotation** (mỗi lần refresh cấp token mới và vô hiệu hóa token cũ).
- **Logout và thu hồi token**:
  - Hiện tại chỉ cần logout để xóa SSO session của hệ thống hiện tại (không xóa phiên ở hệ thống khác) và thu hồi refresh token qua Token Revocation Endpoint (`/oauth2/revoke`).
- **Tổ chức package**:
  - Giữ cấu trúc tinh gọn dưới base package `org.example.ssoserver`, chỉ tạo package cấu hình/bảo mật thực sự sử dụng cho Authorization Server In-Memory, không tạo sẵn các package rỗng theo nguyên tắc tại [coding.md](../standards/coding.md).

### 2. Định hướng phát triển giai đoạn sau — PROPOSED

- **Service-to-Service**: Bổ sung loại client Service-to-Service sử dụng grant type `client_credentials`.
- **Lưu trữ Database**: Chuyển user login cùng dữ liệu client, authorization và consent từ In-Memory sang Database.
- **Quản lý key nâng cao**: Triển khai Key Rotation tự động và tích hợp KMS/HSM.
- **Bảo vệ Refresh Token nâng cao**: Theo dõi **Token Family / Reuse Detection** (phát hiện refresh token cũ bị dùng lại thì thu hồi toàn bộ chuỗi token liên quan).
- **Logout & Revocation nâng cao**:
  - Đổi luồng logout để khi đăng xuất tại Authorization Server sẽ tự động thu hồi các refresh token của user.
  - Phát triển Single Logout (đăng xuất một nơi sẽ xóa phiên ở tất cả hệ thống) và blacklist/denylist cả access token.
- **Triển khai tự động (CD)**: Bổ sung pipeline Continuous Deployment (đóng gói artifact/container, đẩy lên môi trường staging/production và tích hợp Secret Manager) sau khi hoàn thiện MVP1 và chọn hạ tầng triển khai.
