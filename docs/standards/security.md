# Quy chuẩn bảo mật

## 1. Phạm vi và trạng thái chính sách

CONFIRMED: Các nguyên tắc bảo vệ credential, tuân thủ giao thức, kiểm soát truy cập và kiểm chứng trong tài liệu này là quy chuẩn bắt buộc khi chức năng tương ứng được triển khai, kể cả khi không sử dụng AI. Chúng không yêu cầu tạo ngay mọi chức năng được nhắc tới. Các lựa chọn ghi PROPOSED hoặc OPEN chưa phải requirement đã chốt. Quy ước trạng thái nằm trong [instructions.md](../ai/instructions.md).

Hiện trạng và phạm vi dự án nằm trong [overview.md](../architecture/overview.md). Tài liệu này không xác nhận các cơ chế dưới đây đã triển khai hoặc đã được kiểm chứng.

Trước khi đưa chức năng vào môi trường sử dụng thực tế, phải xác định các yêu cầu áp dụng và có bằng chứng kiểm tra. Hạng mục chưa triển khai phải được ghi rõ, không mặc nhiên coi dependency hoặc cấu hình mặc định là đủ.

### Trách nhiệm theo vai trò

| Vai trò | Trách nhiệm liên quan |
| --- | --- |
| Authorization Server | Xác thực người dùng trực tiếp hoặc qua nguồn danh tính tin cậy, kiểm tra client/grant, cấp token và thực thi chính sách quản lý token đã chọn; cung cấp metadata/JWKS khi áp dụng |
| OAuth2 Client | Khởi tạo authorization request, quản lý giao dịch và PKCE; kiểm tra state/nonce khi áp dụng và xử lý token/ID token theo flow |
| Resource Server | Xác thực access token (JWT hoặc introspection tùy thiết kế), kiểm tra audience và quyền truy cập tài nguyên/API |

Một ứng dụng có thể giữ nhiều vai trò, nhưng phải được xác nhận trong phạm vi thiết kế. Không triển khai thêm Client hoặc Resource Server vào SSO Server chỉ vì chúng được nhắc tới ở đây. Bên nhận token phải xác thực token phù hợp với vai trò; trách nhiệm này không chuyển hết cho Authorization Server.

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

Khi triển khai ký JWT (phạm vi từng giai đoạn xem tại [overview.md](../architecture/overview.md)):

- CONFIRMED (Giai đoạn 1): Access token dạng self-contained JWT, ký bằng `RS256` (RSA + SHA-256) với RSA Asymmetric Key Pair 2048-bit. Authorization Server dùng private key để ký JWT access token; Resource Server dùng public key để xác minh chữ ký thông qua JWKS endpoint.
- CONFIRMED (Giai đoạn 1): Sử dụng `kid` để định danh signing key, chuẩn bị cho Key Rotation trong tương lai.
- CONFIRMED (Giai đoạn 1): Không công bố private key qua JWKS. Môi trường Dev sinh RSA key pair riêng, lưu local và không commit private key lên Git; không tạo lại key mỗi lần ứng dụng khởi động. Môi trường Production dùng key pair riêng biệt với Dev, quản lý private key an toàn qua Secret Manager hoặc KMS tùy hạ tầng triển khai.
- PROPOSED (Giai đoạn sau): Triển khai Key Rotation tự động với khoảng chuyển tiếp cho public key cũ (giới hạn bởi thời gian sống token) và tích hợp KMS/HSM; khi key bị lộ phải có quy trình thu hồi khẩn cấp.
- Không đưa secret hoặc dữ liệu cá nhân không cần thiết vào claim; JWT có chữ ký không đồng nghĩa với payload được mã hóa.

## 4. Cấp token và refresh token

- Client chỉ được nhận grant, scope và audience đã đăng ký; không tự nâng quyền theo input của client.
- Khi triển khai Authorization Code, áp dụng PKCE `S256` làm chuẩn bảo mật của dự án; redirect URI phải được đối chiếu chính xác với đăng ký theo quy tắc giao thức (bao gồm ngoại lệ loopback port khi áp dụng). Không dùng implicit grant hoặc resource owner password credentials grant. Danh sách client và grant theo từng giai đoạn nằm tại [overview.md](../architecture/overview.md).
- Code phải ngắn hạn, dùng một lần và ràng buộc với client cùng giao dịch tương ứng.
- Refresh token phải ràng buộc với client và grant, không được mở rộng scope khi refresh.

Tham khảo: [RFC 9700 — OAuth 2.0 Security Best Current Practice](https://www.rfc-editor.org/rfc/rfc9700.html).

### Chính sách và lựa chọn refresh token

- CONFIRMED (Giai đoạn 1): Hỗ trợ `refresh_token` cho luồng `authorization_code` (áp dụng theo phạm vi client tại [overview.md](../architecture/overview.md)).
- CONFIRMED (Giai đoạn 1): Thời hạn sống (TTL) của authorization code, access token và refresh token được chốt và cấu hình riêng theo từng hệ thống client (`client_id`); access token giữ TTL ngắn theo mức độ rủi ro của từng loại client.
- CONFIRMED (Giai đoạn 1): Bật cơ chế chống replay bằng **Refresh Token Rotation** — mỗi lần refresh thành công sẽ cấp refresh token mới và vô hiệu hóa refresh token cũ.
- PROPOSED (Giai đoạn sau): Theo dõi **Token Family / Reuse Detection** để phát hiện hành vi dùng lại refresh token cũ đã xoay vòng, từ chối token cũ và thu hồi toàn bộ family liên quan; ghi security event không chứa token. Khi triển khai mức này phải chốt cách xử lý đồng thời, retry và lỗi giữa chừng; không mặc định cấu hình xoay vòng cơ bản của framework đã bao gồm đầy đủ token family/reuse detection.
- CONFIRMED: Trước khi triển khai refresh token, phải chọn và kiểm chứng cơ chế bảo vệ phù hợp loại client. RFC 9700 yêu cầu public client dùng sender-constrained refresh token hoặc rotation để phát hiện replay; rotation không phải lựa chọn duy nhất trong tiêu chuẩn. Token family và cách lưu trữ là quyết định thiết kế cần xác nhận riêng.

## 5. Revocation và logout

- Khi hỗ trợ refresh token hoặc grant có thể thu hồi, phải có khả năng thu hồi khi phát hiện compromise hoặc có sự kiện bảo mật yêu cầu kết thúc quyền truy cập.
- CONFIRMED (Giai đoạn 1): Khi logout chỉ xóa SSO session của hệ thống hiện tại (không xóa hệ thống khác), tách biệt với việc thu hồi refresh token qua Token Revocation Endpoint (`/oauth2/revoke`) do client gọi.
- PROPOSED (Giai đoạn sau): Khi logout tại Authorization Server sẽ tự động thu hồi các refresh token của user; mở rộng sang xóa một nơi sẽ xóa tất cả (Single Logout) và blacklist/denylist cả access token.
- OPEN: Chính sách thu hồi token khi khóa tài khoản người dùng.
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
- OAuth2 Client phải có biện pháp chống CSRF gắn với giao dịch authorization theo flow, kiểm tra `state` khi sử dụng; với OIDC phải kiểm tra `nonce` khi flow yêu cầu hoặc request đã gửi nonce. Không redirect đến URL tùy ý từ input. Không tự chuyển các trách nhiệm kiểm tra phía Client thành tính năng của Authorization Server.
- Cookie session phải có `HttpOnly`, `Secure` trên HTTPS và `SameSite` phù hợp luồng thực tế. Phải kiểm thử hết hạn session, session fixation và logout.

## 7. Vận hành và dữ liệu nhạy cảm

- Dùng HTTPS cho môi trường thực tế; không bỏ xác thực chứng chỉ TLS. HTTP local development phải được tách khỏi cấu hình production.
- Không ghi access token, refresh token, authorization code, password, client secret, private key hoặc header credential vào log, trace, metric hay thông báo lỗi.
- Chỉ log metadata cần thiết như loại sự kiện, kết quả và correlation ID; hạn chế dữ liệu định danh và quyền truy cập log.
- Audit sự kiện bảo mật của các cơ chế thực sự được triển khai, như login thất bại, cấp quyền, rotation/reuse nếu được chọn, revocation và thay đổi cấu hình; không lưu credential.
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
| Dùng lại refresh token hoặc refresh đồng thời, khi có hỗ trợ | Thực thi cơ chế chống replay đã xác nhận; nếu chọn token family/reuse detection thì kiểm tra việc thu hồi theo chính sách đó |
| Refresh sau revocation hoặc hết hạn; tài khoản bị khóa theo chính sách đã chốt | Không cấp token mới trái chính sách |
| Thu hồi JWT nhưng Resource Server xác thực offline | Đo và xác nhận giới hạn hiệu lực thu hồi đã công bố |
| Request thay đổi trạng thái dùng session thiếu/sai CSRF token | Từ chối trước khi thay đổi dữ liệu |
| Gọi trực tiếp backend để vượt Gateway hoặc UI | Chính sách truy cập vẫn được thực thi |
| Input chứa credential hoặc xử lý phát sinh exception | Không rò dữ liệu nhạy cảm qua log hoặc response |

- Test phải chạy qua security filter chain và kiểm tra cả response lẫn việc dữ liệu không bị thay đổi trái phép. Mock user đơn thuần không thay thế test xác thực JWT thật.
- Dùng key và credential chỉ dành cho test; test không sử dụng tài khoản hoặc dữ liệu production.
- Nếu cần `spring-security-test` hoặc công cụ khác, phải kiểm tra và khai báo dependency phù hợp trong source hiện tại.
- Test phải có cả trường hợp được phép và bị từ chối để tránh cấu hình chặn toàn bộ vẫn được đánh giá là đúng.

## 9. Điều kiện phát hành

- Với chức năng phát hành, có danh sách endpoint public/protected và chính sách scope/audience, TTL, quản lý key, phạm vi revocation tương ứng khi áp dụng. Quyết định OPEN/PROPOSED có ảnh hưởng đến chức năng đó phải được giải quyết trước; không bắt triển khai các tính năng ngoài phạm vi chỉ để hoàn thành checklist.
- Các kiểm thử bảo mật áp dụng phải đạt; không bỏ qua test bằng cách tắt filter, CSRF hoặc authentication trong cấu hình thực tế.
- Mọi ngoại lệ phải có phạm vi, lý do, biện pháp bù trừ, người chịu trách nhiệm và thời hạn được ghi nhận trong review bảo mật. Không âm thầm hạ tiêu chuẩn để chức năng chạy được.
