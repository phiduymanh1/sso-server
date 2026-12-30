# Bản đồ ngữ cảnh dự án (Context Map)

> Tài liệu này giúp AI định vị nhanh thành phần, cấu hình, endpoint và tiến độ hiện có của dự án. **Không** coi nội dung tại đây là bằng chứng thay thế cho source code hoặc kết quả test; luôn đọc trực tiếp file đích trước khi chỉnh sửa.
>
> **Quy tắc giữ gọn & tách file**: Chỉ liệt kê bề mặt chính (module, config, thành phần dùng chung, endpoint, tiến độ); không ghi chi tiết DTO hay helper nội bộ lẻ. Khi file vượt ~150–200 dòng hoặc phát sinh nhóm API nghiệp vụ lớn, tách phần chi tiết sang `docs/ai/api-index.md` / `docs/ai/commons.md` và giữ file này làm mục lục tổng.

## 1. Thành phần & cấu hình đã triển khai

| Thành phần | Đường dẫn | Vai trò & ghi chú |
| --- | --- | --- |
| `SsoServerApplication` | `src/main/java/org/example/ssoserver/SsoServerApplication.java` | Entry point Spring Boot (chưa bật `@ConfigurationPropertiesScan`). |
| `RsaKeyProperties` | `src/main/java/org/example/ssoserver/security/RsaKeyProperties.java` | Record `@ConfigurationProperties(prefix = "sso.security.jwt")` cho `privateKeyLocation`, `publicKeyLocation`, `keyId` có kiểm tra fail-fast; được kích hoạt tại `JwtConfig`. |
| `RsaKeyLoader` | `src/main/java/org/example/ssoserver/security/RsaKeyLoader.java` | `@Component` đọc PKCS#8 private key và X.509 public key qua `RsaKeyConverters`, kiểm tra tối thiểu 2048-bit và khớp cặp (`modulus` + `publicExponent`), dựng Nimbus `RSAKey` (`RS256`, `KeyUse.SIGNATURE`, `kid`). |
| `JwtConfig` | `src/main/java/org/example/ssoserver/security/JwtConfig.java` | `@Configuration` kích hoạt `RsaKeyProperties`, khai báo bean `JWKSource<SecurityContext>` (`ImmutableJWKSet`) và `JwtDecoder` qua `OAuth2AuthorizationServerConfiguration`. |
| `application.yaml` | `src/main/resources/application.yaml` | Cấu hình chung (`spring.application.name: SSOServer`), không có fallback secret hay profile mặc định. |
| `application-dev.yaml` | `src/main/resources/application-dev.yaml` | Profile `dev`: import `optional:file:.env[.properties]`, nạp `sso.security.jwt.*` từ biến môi trường / `.env` hoặc mặc định `./keys/dev-*.pem`. |
| `application-prod.yaml` | `src/main/resources/application-prod.yaml` | Profile `prod`: bắt buộc nạp `sso.security.jwt.*` từ biến môi trường (không fallback). |
| `application-test.yaml` | `src/test/resources/application-test.yaml` | Profile `test`: cấu hình `key-id` mặc định; đường dẫn file PEM test được sinh động qua `TestRsaKeys.registerProperties(...)`. |
| `.env.example` | `.env.example` | File mẫu biến môi trường local cho Dev (không chứa secret thật); người dùng copy/chỉnh sang `.env`. |
| `.editorconfig` | `.editorconfig` | Chuẩn hóa indent, UTF-8, line endings và EOF newline cho mọi IDE. |
| `CI workflow` | `.github/workflows/ci.yml` | GitHub Actions CI chạy `./mvnw -B spotless:check test` trên JDK 21 khi push/PR vào `main` (hoặc chạy tay). |
| `Dependabot` | `.github/dependabot.yml` | Tự động kiểm tra cập nhật/bản vá bảo mật hằng tuần (cooldown 30 ngày) cho Maven và GitHub Actions. |
| `.gitignore` | `.gitignore` | Đã chặn `.env`, `.env.local`, `keys/`, `*.pem`, `*.key`. |

## 2. Test hiện có

| Test class | Đường dẫn | Phạm vi kiểm tra |
| --- | --- | --- |
| `SsoServerApplicationTests` | `src/test/java/org/example/ssoserver/SsoServerApplicationTests.java` | Kiểm tra khởi tạo Spring Boot context với profile `test` và cặp RSA key sinh động qua `@DynamicPropertySource`. |
| `RsaKeyPropertiesTests` | `src/test/java/org/example/ssoserver/security/RsaKeyPropertiesTests.java` | 12 test kiểm tra fail-fast trong compact constructor và binding qua `ApplicationContextRunner`. |
| `RsaKeyLoaderTests` | `src/test/java/org/example/ssoserver/security/RsaKeyLoaderTests.java` | 7 unit test (dùng `TestRsaKeys` sinh RSA key động trong RAM) kiểm tra nạp 2048/3072-bit, fail-fast khi null, PEM lỗi, key < 2048-bit và key không khớp cặp. |
| `JwtConfigTests` | `src/test/java/org/example/ssoserver/security/JwtConfigTests.java` | 6 test dùng `ApplicationContextRunner` kiểm chứng ký/xác minh JWT (`RS256`, `kid`), từ chối payload bị sửa, từ chối key lạ, từ chối JWT hết hạn, JWKS không lộ tham số private và fail-fast khi thiếu cấu hình. |

## 3. Endpoint OAuth2 / OIDC & Security

- Chưa triển khai cấu hình tùy chỉnh cho `SecurityFilterChain`, `JWKSource`, `RegisteredClientRepository` hoặc `UserDetailsService`.
- Chưa có REST API nghiệp vụ riêng (theo [overview.md](../architecture/overview.md), MVP1 là Authorization Server thuần túy).

## 4. Tiến độ MVP1

- [x] Khởi tạo project Spring Boot 4.1.2 + Spring Security 7.1.2 / OAuth2 Authorization Server (Java 21)
- [x] Tạo `RsaKeyProperties` với fail-fast validation và unit test
- [x] Tách cấu hình profile `dev` / `prod` / `test` và cập nhật `.gitignore` chặn file key
- [x] Triển khai `RsaKeyLoader` đọc PEM key (PKCS#8/X.509), kiểm tra bảo mật cặp khóa và unit test (`TestRsaKeys` sinh key động)
- [x] Tạo `JwtConfig` kích hoạt `RsaKeyProperties`, khai báo `JWKSource<SecurityContext>` (`RS256`, `kid`), `JwtDecoder` và nối test key động cho `@SpringBootTest`
- [x] Viết test kiểm chứng ký/xác minh JWT (`RS256`, `kid`), JWKS không lộ private key và fail-fast khi thiếu cấu hình (`JwtConfigTests`)
- [ ] Cấu hình `SecurityFilterChain` cho Authorization Server và xác thực người dùng
- [ ] Cấu hình In-Memory `RegisteredClientRepository` (Confidential + Public Client, PKCE `S256`, TTL theo client, Refresh Token Rotation) và `UserDetailsService` (`BCrypt`)
- [ ] Kiểm thử tích hợp các luồng OAuth2/OIDC, revocation (`/oauth2/revoke`) và logout

## 5. Bước tiếp theo gần nhất

1. Cấu hình `SecurityFilterChain` cho Authorization Server và xác thực người dùng.
2. Cấu hình In-Memory `RegisteredClientRepository` (Confidential + Public Client, PKCE `S256`, TTL theo client, Refresh Token Rotation) và `UserDetailsService` (`BCrypt`).

## 6. Ghi chú môi trường kiểm tra

- Nền tảng hiện tại theo `pom.xml`: **Java 21**, **Spring Boot 4.1.2**, **Spring Security / OAuth2 Authorization Server 7.1.2**, **Spotless 3.11.0** (`palantir-java-format 2.50.0`). Khi triển khai cấu hình OAuth2/Security, bám API của Spring Boot 4 / Spring Security 7.
- Dùng Maven Wrapper: `.\mvnw.cmd test` (Windows) hoặc `./mvnw test` (Linux/macOS) với `JAVA_HOME` trỏ tới **JDK 21**.
- Format code Java bằng Spotless: `.\mvnw.cmd spotless:apply` (tự format) và `.\mvnw.cmd spotless:check` (kiểm tra format như CI).
