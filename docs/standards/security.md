# Quy chuẩn bảo mật

## 1. Tính bắt buộc và hiện trạng

Đây là tiêu chuẩn bắt buộc đối với mọi người phát triển, review, kiểm thử và vận hành hệ thống, kể cả khi không sử dụng AI. “Phải” và “không được” là yêu cầu tuân thủ.

Source hiện có Spring Boot 3.3.5 và dependency Spring Authorization Server, nhưng chưa có cấu hình bảo mật riêng hoặc bộ test bảo mật chuyên biệt trong các file source đã kiểm tra. Tài liệu này đặt ra tiêu chuẩn cần đáp ứng; không xác nhận các cơ chế dưới đây đã triển khai hoặc đã được kiểm chứng.

Trước khi đưa chức năng vào môi trường sử dụng thực tế, phải xác định các yêu cầu áp dụng và có bằng chứng kiểm tra. Hạng mục chưa triển khai phải được ghi rõ, không mặc nhiên coi dependency hoặc cấu hình mặc định là đủ.

## 2. Password, secret và key

- Không hardcode hoặc commit password, client secret, private key, credential database hay secret vận hành vào source, cấu hình, tài liệu hoặc bộ sưu tập API.
- Cấp secret từ secret manager hoặc cấu hình ngoài repository có kiểm soát truy cập. Không đặt giá trị thật làm fallback cho cấu hình thiếu.
- Phân tách secret giữa các môi trường; cấp quyền tối thiểu, có cơ chế rotation và thu hồi. Nếu bị lộ, phải thay hoặc thu hồi ngay; xóa khỏi file hiện tại không xử lý được bản đã lộ trong lịch sử.
- Production phải từ chối khởi động nếu thiếu cấu hình bảo mật bắt buộc; không tự chuyển sang credential thử nghiệm.

Tham khảo: [OWASP Secrets Management](https://cheatsheetseries.owasp.org/cheatsheets/Secrets_Management_Cheat_Sheet.html).

- Password người dùng phải được lưu bằng password hashing thích nghi, có salt, thông qua thư viện được duy trì; không dùng plaintext, mã hóa có thể giải ngược hoặc hash nhanh đơn thuần.
- Chọn thuật toán và work factor theo hướng dẫn hiện hành và benchmark trên môi trường triển khai. Không dùng `NoOpPasswordEncoder` hoặc `{noop}` cho tài khoản thực tế.
- Client secret dùng để đối chiếu phải được hash khi cơ chế authentication hỗ trợ. Credential buộc phải khôi phục để gọi hệ thống khác phải được lưu trong kho secret hoặc mã hóa với key quản lý riêng.

Tham khảo: [OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).

## 3. Ký và xác thực JWT

- Dùng thư viện bảo mật đã được framework hỗ trợ; không tự viết thuật toán mật mã hoặc coi decode Base64 là xác thực.
- JWT phải được kiểm tra chữ ký bằng key tin cậy và algorithm allowlist cấu hình phía server. Từ chối `alg=none`, algorithm không được phép và kiểu key không tương thích.
- Key phải thuộc issuer tin cậy. Không lấy URL key từ header token tùy ý; `kid` chỉ dùng để chọn trong tập key đã tin cậy.
- Với access token JWT, bắt buộc kiểm tra `iss`, `aud`, `exp`, `nbf` nếu có và loại token theo contract. Clock skew phải nhỏ, hữu hạn và được cấu hình rõ.
- Không dùng ID token thay access token. Scope và role phải được kiểm tra theo endpoint và hành động.

Tham khảo: [RFC 8725 — JWT Best Current Practices](https://www.rfc-editor.org/rfc/rfc8725.html).

Quy định riêng của dự án khi triển khai ký JWT:

- Dùng chữ ký bất đối xứng; Authorization Server giữ private key, bên xác thực chỉ nhận public key.
- Không công bố private key qua JWKS. Production phải lưu key bền vững, có bảo vệ; không sinh key mới sau mỗi lần khởi động.
- Có kế hoạch rotation với khoảng chuyển tiếp cho public key cũ, giới hạn bởi thời gian sống token; khi key bị lộ phải có quy trình thu hồi khẩn cấp.
- Không đưa secret hoặc dữ liệu cá nhân không cần thiết vào claim; JWT có chữ ký không đồng nghĩa với payload được mã hóa.

## 4. Cấp token và refresh token

- Client chỉ được nhận grant, scope và audience đã đăng ký; không tự nâng quyền theo input của client.
- Authorization Code dùng PKCE `S256`; redirect URI phải được đối chiếu chính xác với đăng ký. Không dùng implicit grant hoặc resource owner password credentials grant.
- Code phải ngắn hạn, dùng một lần và ràng buộc với client cùng giao dịch tương ứng.
- Refresh token phải ràng buộc với client và grant, không được mở rộng scope khi refresh.

Tham khảo: [RFC 9700 — OAuth 2.0 Security Best Current Practice](https://www.rfc-editor.org/rfc/rfc9700.html).

Chính sách bắt buộc của dự án khi hỗ trợ refresh token:

- Áp dụng rotation: mỗi lần refresh thành công cấp token mới và vô hiệu token cũ bằng thao tác atomic.
- Lưu quan hệ token family để phát hiện reuse; khi token cũ bị dùng lại, từ chối và thu hồi family liên quan, ghi security event không chứa token.
- Quy định cách xử lý request đồng thời, retry và lỗi giữa chừng; không có khoảng thời gian cho phép token cũ tiếp tục cấp token không kiểm soát.
- Access token phải có TTL ngắn; refresh token phải có thời hạn tuyệt đối và thời hạn không hoạt động. Giá trị cụ thể phải được cấu hình, ghi nhận và kiểm thử trước khi triển khai.

## 5. Revocation và logout

- Phải có khả năng thu hồi refresh token hoặc grant khi logout theo phạm vi đã định, phát hiện compromise, khóa tài khoản hoặc có sự kiện bảo mật yêu cầu kết thúc quyền truy cập.
- Revocation endpoint phải kiểm tra client và quyền thu hồi; không để một client thu hồi token của client khác tùy ý.
- Thu hồi refresh token phải ngăn cấp access token tiếp theo từ grant đã thu hồi. Quy định rõ tác động đến token liên quan.
- Logout session, thu hồi refresh token và vô hiệu access token là các thao tác riêng; phải mô tả chính xác tác động thực tế.
- JWT xác thực offline có thể vẫn được chấp nhận đến khi hết hạn. Nếu yêu cầu thu hồi có hiệu lực sớm hơn, phải có cơ chế kiểm tra trạng thái, denylist hoặc giải pháp tương đương tại bên xác thực, với độ trễ tối đa được công bố và kiểm thử.

Tham khảo: [RFC 7009 — OAuth 2.0 Token Revocation](https://www.rfc-editor.org/rfc/rfc7009.html).

## 6. Authentication, authorization và CSRF

- Endpoint phải được bảo vệ theo nguyên tắc mặc định từ chối; endpoint public phải được liệt kê rõ. Không dùng `permitAll()` diện rộng để xử lý lỗi cấu hình.
- Kiểm tra quyền trên server, bao gồm quyền đối với từng đối tượng và tenant nếu có; không chỉ dựa vào UI hoặc việc đã đăng nhập.
- Không vô hiệu CSRF toàn cục một cách tùy tiện. Endpoint dùng cookie hoặc session do browser tự gửi phải có bảo vệ CSRF cho thao tác thay đổi trạng thái.
- Chỉ loại trừ CSRF cho matcher cụ thể khi đã xác định cơ chế credential không tạo rủi ro tương ứng. “REST” hoặc “stateless” tự nó không chứng minh miễn nhiễm CSRF.

Tham khảo: [Spring Security — CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

- CORS phải giới hạn origin, method và header cần thiết; không coi CORS là authorization hoặc biện pháp thay thế CSRF.
- Luồng browser phải kiểm tra `state` gắn với giao dịch và `nonce` khi áp dụng OIDC; không redirect đến URL tùy ý từ input.
- Cookie session phải có `HttpOnly`, `Secure` trên HTTPS và `SameSite` phù hợp luồng thực tế. Phải kiểm thử hết hạn session, session fixation và logout.

## 7. Vận hành và dữ liệu nhạy cảm

- Dùng HTTPS cho môi trường thực tế; không bỏ xác thực chứng chỉ TLS. HTTP local development phải được tách khỏi cấu hình production.
- Không ghi access token, refresh token, authorization code, password, client secret, private key hoặc header credential vào log, trace, metric hay thông báo lỗi.
- Chỉ log metadata cần thiết như loại sự kiện, kết quả và correlation ID; hạn chế dữ liệu định danh và quyền truy cập log.
- Audit sự kiện login thất bại, cấp quyền, rotation, reuse, revocation và thay đổi cấu hình bảo mật mà không lưu credential.
- Login và token endpoint phải có giới hạn tần suất phù hợp; thông báo lỗi không được tiết lộ tài khoản có tồn tại hay không.
- Giới hạn truy cập endpoint quản trị, Actuator và cấu hình chẩn đoán. Không công bố stack trace hoặc cấu hình nội bộ cho client.
- Phải theo dõi lỗ hổng dependency, cập nhật bản vá và kiểm thử hồi quy bảo mật trước khi phát hành.

## 8. Kiểm thử truy cập trái phép

Các tình huống áp dụng phải có test tự động hoặc bằng chứng kiểm thử tái lập được:

| Tình huống | Kết quả bắt buộc |
| --- | --- |
| API bảo vệ thiếu token hoặc token sai định dạng | Từ chối, không trả dữ liệu bảo vệ; API Bearer trả 401 |
| JWT sửa payload/chữ ký, sai key hoặc algorithm | Từ chối authentication |
| Sai issuer, sai audience, hết hạn hoặc chưa tới `nbf` | Từ chối token |
| Dùng ID token gọi API | Từ chối loại token không phù hợp |
| Token hợp lệ nhưng thiếu scope/role | Từ chối authorization; thông thường trả 403 |
| Truy cập dữ liệu của user/tenant khác | Từ chối, không lộ dữ liệu; 403 hoặc 404 theo contract |
| Client sai secret, redirect URI sai hoặc PKCE sai/thiếu | Không cấp code hoặc token trái phép |
| Dùng lại authorization code | Không cấp token lần hai |
| Dùng lại refresh token sau rotation hoặc refresh đồng thời | Không cấp vượt chính sách; reuse kích hoạt thu hồi family |
| Refresh sau revocation, hết hạn hoặc tài khoản bị khóa | Không cấp token mới |
| Thu hồi JWT nhưng Resource Server xác thực offline | Đo và xác nhận giới hạn hiệu lực thu hồi đã công bố |
| Request thay đổi trạng thái dùng session thiếu/sai CSRF token | Từ chối trước khi thay đổi dữ liệu |
| Gọi trực tiếp backend để vượt Gateway hoặc UI | Chính sách truy cập vẫn được thực thi |
| Input chứa credential hoặc xử lý phát sinh exception | Không rò dữ liệu nhạy cảm qua log hoặc response |

- Test phải chạy qua security filter chain và kiểm tra cả response lẫn việc dữ liệu không bị thay đổi trái phép. Mock user đơn thuần không thay thế test xác thực JWT thật.
- Dùng key và credential chỉ dành cho test; test không sử dụng tài khoản hoặc dữ liệu production.
- Nếu cần `spring-security-test` hoặc công cụ khác, phải khai báo dependency phù hợp; hiện chưa có dependency này được khai báo trực tiếp.
- Test phải có cả trường hợp được phép và bị từ chối để tránh cấu hình chặn toàn bộ vẫn được đánh giá là đúng.

## 9. Điều kiện phát hành

- Có danh sách endpoint public/protected, chính sách scope/audience, TTL, quản lý key và phạm vi revocation rõ ràng.
- Các kiểm thử bảo mật áp dụng phải đạt; không bỏ qua test bằng cách tắt filter, CSRF hoặc authentication trong cấu hình thực tế.
- Mọi ngoại lệ phải có phạm vi, lý do, biện pháp bù trừ, người chịu trách nhiệm và thời hạn được ghi nhận trong review bảo mật. Không âm thầm hạ tiêu chuẩn để chức năng chạy được.
