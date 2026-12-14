# Quy chuẩn làm việc với Git

## 1. Phạm vi

Tài liệu này quy định thống nhất cách đặt tên nhánh, viết commit message và các nguyên tắc cơ bản khi thao tác Git trong dự án SSO Server.

## 2. Quy ước nhánh (Branch naming)

- `main` là nhánh chính, giữ ở trạng thái ổn định (build và test đạt). Không phát triển trực tiếp tính năng đang dở trên `main`.
- Nhánh làm việc đặt tên theo định dạng:

```text
<type>/<kebab-case-description>
```

- Chỉ dùng chữ thường không dấu, phân tách từ bằng dấu gạch ngang `-`, ngắn gọn và thể hiện rõ mục tiêu.

| Prefix | Mục đích | Ví dụ |
| --- | --- | --- |
| `feature/` | Phát triển tính năng mới | `feature/jwt-signing-keys`, `feature/oauth2-pkce` |
| `fix/` | Sửa lỗi | `fix/rsa-key-validation` |
| `docs/` | Cập nhật tài liệu, đặc tả, quy chuẩn | `docs/git-conventions` |
| `refactor/` | Tái cấu trúc code, không đổi hành vi | `refactor/security-config` |
| `test/` | Bổ sung hoặc chỉnh sửa test | `test/jwt-verification` |
| `chore/` | Cấu hình build, dependency, công cụ | `chore/update-maven-wrapper` |

## 3. Quy ước Commit Message

Áp dụng chuẩn **Conventional Commits** với định dạng:

```text
<type>(<scope>): <mô tả ngắn>
```

Trong đó `(<scope>)` là tùy chọn nhưng khuyến khích dùng khi thay đổi thuộc phạm vi rõ ràng.

### Danh sách `type`

| Type | Khi sử dụng |
| --- | --- |
| `feat` | Thêm tính năng mới (dùng `feat`, không dùng `feature`) |
| `fix` | Sửa lỗi |
| `docs` | Chỉ thay đổi tài liệu |
| `refactor` | Tái cấu trúc code, không thêm tính năng hay sửa lỗi |
| `test` | Thêm hoặc cập nhật test |
| `chore` | Cập nhật build, dependency, cấu hình công cụ |
| `style` | Định dạng code (khoảng trắng, indent) không ảnh hưởng logic |

### Gợi ý `scope` trong dự án

`security`, `jwt`, `oauth2`, `config`, `mvp1`, `docs`, `build`.

### Quy tắc viết tiêu đề và nội dung

- Dùng thể mệnh lệnh (imperative), chữ thường ở đầu mô tả, không kết thúc bằng dấu chấm `.`.
- Giữ dòng tiêu đề ngắn gọn (khuyến nghị tối đa 72 ký tự).
- Nếu cần giải thích lý do hoặc ngữ cảnh thay đổi, cách một dòng trống sau tiêu đề rồi viết phần nội dung chi tiết.

### Ví dụ

**Nên dùng:**

```text
feat(security): add RsaKeyProperties with fail-fast validation
docs(standards): add git branching and commit conventions
fix(jwt): reject blank keyId during startup binding
test(security): cover missing key resource binding failure
```

**Tránh dùng:**

```text
future: add rsa key
update code
fix bug.
```

## 4. Nguyên tắc thao tác và bảo mật

- **Tách commit theo mục đích**: Mỗi commit nên tương ứng với một thay đổi logic rõ ràng; tránh gộp chung tài liệu không liên quan vào cùng commit tính năng.
- **Kiểm tra trước khi commit**: Chạy `.\mvnw.cmd test` (Windows) hoặc `./mvnw test` (Linux/macOS) trước khi commit thay đổi code.
- **Không commit dữ liệu nhạy cảm**: Tuyệt đối không commit private key (`.pem`, `.key`, `.p12`, `.jks`), password, client secret hoặc file cấu hình chứa credential thật lên Git (xem thêm [security.md](security.md)).
- **Bảo vệ lịch sử nhánh chính**: Không force-push hoặc viết lại lịch sử đã đẩy lên `main`.

### Quy trình tạo nhánh nhanh từ `main`

```powershell
git switch -c feature/<ten-tinh-nang>
```
