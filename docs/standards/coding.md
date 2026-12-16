# Quy chuẩn lập trình Java Backend

## 1. Phạm vi và hiện trạng

Tài liệu quy định cách viết code Java Backend thống nhất trong dự án. Các quy tắc cho thành phần chưa tồn tại là chuẩn áp dụng khi bổ sung, không phải mô tả kiến trúc đã triển khai.

Hiện trạng dự án nằm trong [overview.md](../architecture/overview.md). Khi triển khai, đối chiếu `pom.xml`, source, cấu hình và test để xác nhận nền tảng/dependency thực tế; không giả định JPA, Bean Validation, Lombok hoặc MapStruct đã sẵn sàng.

## 2. Naming conventions và formatting

- Package viết thường; class, interface, enum và record dùng `PascalCase`.
- Method, field và biến dùng `camelCase`; hằng số dùng `UPPER_SNAKE_CASE`.
- Dùng tên thể hiện ý nghĩa nghiệp vụ; tránh viết tắt khó hiểu và tên chung chung như `data`, `temp`, `manager` khi có tên chính xác hơn.
- Tên method thể hiện hành động; boolean thể hiện điều kiện, ví dụ `isEnabled()` hoặc `hasPermission()`.
- Dùng tiếng Anh cho identifier; giữ thuật ngữ nghiệp vụ nhất quán.
- File Java trùng tên public type. Dùng explicit import, tránh wildcard import.
- Code Java mới dùng 4 spaces để indent, dấu mở ngoặc cùng dòng và cách dòng theo file Java hiện có. Không reformat file không liên quan.
- Comment giải thích lý do, ràng buộc hoặc quyết định khó thấy; tránh diễn giải lại câu lệnh.
- **JavaDoc có chọn lọc**: viết JavaDoc ngắn cho public class/record cấu hình, interface/contract chính và method có ràng buộc đặc biệt (ví dụ fail-fast, thứ tự `@Order`, ngoại lệ bảo mật); không viết JavaDoc máy móc chỉ lặp lại tên hàm hoặc getter/setter đơn giản.
- **Biến môi trường & cấu hình**: đặt tên biến môi trường theo prefix thống nhất `SSO_<NHOM>_<TEN>` (ví dụ `SSO_JWT_*`); mỗi khi thêm biến môi trường mới vào `application-*.yaml`, cập nhật mẫu giá trị giả tương ứng vào `.env.example`.

## 3. Source layout và package structure

- Production code đặt trong `src/main/java`, resource trong `src/main/resources`, test trong `src/test/java` và test resource trong `src/test/resources` khi cần.
- Giữ `org.example.ssoserver` là base package hiện tại; đặt thành phần ứng dụng bên dưới để phù hợp component scanning mặc định.
- Khi bổ sung chức năng, nhóm theo feature khi hợp lý; bên trong feature có thể tách `controller`, `dto`, `service`, `repository`, `entity` theo nhu cầu thực tế.
- Đây là định hướng cho code mới, chưa phải cây package đang tồn tại. Không tạo package rỗng hoặc đủ mọi layer cho một chức năng đơn giản.
- Chỉ đặt thành phần dùng chung vào package chung khi đã có nhu cầu sử dụng thực tế; tránh package gom mọi thứ như `util` hoặc `common` thiếu trách nhiệm rõ ràng.

## 4. Trách nhiệm của các thành phần

| Thành phần | Khi sử dụng | Trách nhiệm |
| --- | --- | --- |
| Controller | Có endpoint HTTP do ứng dụng quản lý | Nhận request, kích hoạt validation, gọi xử lý nghiệp vụ và trả response; giữ mỏng |
| DTO | Cần xác định dữ liệu vào/ra của API hoặc ranh giới giữa các thành phần | Chỉ chứa dữ liệu cần thiết cho contract; tách request và response khi mục đích khác nhau |
| Entity | Có mô hình persistence cần ánh xạ với cơ chế lưu trữ đã chọn | Đại diện dữ liệu lưu trữ; không mặc định mọi domain object đều là JPA Entity |
| Service | Có nghiệp vụ hoặc cần phối hợp nhiều thao tác | Chứa business logic và ranh giới transaction khi có persistence hỗ trợ |
| Repository | Có nhu cầu truy cập dữ liệu lưu trữ | Đóng gói thao tác truy vấn và ghi dữ liệu; không chứa xử lý HTTP |
| Configuration | Cần khai báo bean hoặc cấu hình framework | Tập trung cấu hình, tách khỏi nghiệp vụ |

- Không trả trực tiếp persistence Entity từ API; dùng response DTO để kiểm soát contract và dữ liệu được công bố.
- Không dùng DTO làm nơi truy cập database hoặc thực hiện nghiệp vụ.
- Chỉ thêm interface cho Service khi có nhu cầu contract, nhiều implementation hoặc ranh giới thiết kế rõ ràng; không tạo interface chỉ để có một implementation duy nhất.
- Có thể dùng Java record cho DTO bất biến nếu phù hợp serialization và nhu cầu của contract; không bắt buộc dùng record cho mọi DTO.

## 5. Dependency injection và dependency

- Dùng constructor injection cho dependency bắt buộc; ưu tiên field `private final`.
- Không dùng field injection bằng `@Autowired`. Với một constructor, không thêm `@Autowired` khi không cần thiết.
- Không tự khởi tạo dependency do Spring quản lý bằng `new`; vẫn có thể dùng `new` cho DTO, value object và object thông thường.
- Tránh circular dependency; xử lý lại trách nhiệm thay vì che vòng phụ thuộc bằng cơ chế trì hoãn khởi tạo.
- Tận dụng dependency và version management của dự án; chỉ thêm thư viện khi có nhu cầu cụ thể, không thêm để giải quyết việc đơn giản đã có sẵn.

## 6. Exception và API error

- Không nuốt exception, để `catch` rỗng hoặc trả `null` để che lỗi.
- Chỉ bắt exception khi có thể xử lý, bổ sung ngữ cảnh hoặc chuyển đổi có ý nghĩa; giữ nguyên cause khi bọc exception.
- Phân biệt lỗi đầu vào, không tìm thấy dữ liệu, xung đột nghiệp vụ và lỗi hệ thống; ánh xạ HTTP status phù hợp tại ranh giới API.
- Khi có API cần xử lý lỗi chung, tập trung ánh xạ bằng `@RestControllerAdvice` và `@ExceptionHandler`; không lặp lại cùng khối `try/catch` ở mọi Controller.
- Chọn một error response contract nhất quán khi xây dựng API; hiện chưa có contract lỗi riêng trong source.
- Không trả stack trace, thông tin nội bộ hoặc dữ liệu nhạy cảm cho client.

Các quy tắc error contract riêng của ứng dụng ở trên áp dụng cho API nghiệp vụ do dự án thiết kế. Cấu trúc như `{code, message, data}` chỉ là ví dụ, chưa phải contract đã chốt.

- Endpoint OAuth2/OIDC phải giữ HTTP status, header, response body hoặc redirect theo giao thức tương ứng; không tự bọc response thành `ApiResponse` hoặc error envelope của API nghiệp vụ.
- Ví dụ lỗi tại token endpoint có thể là `{"error":"invalid_grant"}`; không áp dụng hình dạng này cho mọi lỗi ở mọi endpoint OAuth2/OIDC.
- `@RestControllerAdvice` không mặc nhiên xử lý lỗi trong Spring Security Filter Chain. Dùng extension point/handler phù hợp của Spring Security hoặc Spring Authorization Server, giữ tương thích giao thức và không lộ chi tiết nhạy cảm.

## 7. Logging và validation

- Dùng logging facade SLF4J, parameterized logging; không dùng `System.out.println()` hoặc `printStackTrace()` cho logging ứng dụng.
- Chọn log level theo mục đích: `DEBUG` cho chẩn đoán chi tiết, `INFO` cho sự kiện vận hành cần theo dõi, `WARN` cho bất thường cần chú ý, `ERROR` cho lỗi xử lý cần điều tra.
- Log có ngữ cảnh đủ truy vết; tránh ghi cùng exception ở nhiều layer.
- Không log password, secret, token, header chứa credential hoặc toàn bộ request/response có dữ liệu nhạy cảm.
- Validate dữ liệu tại ranh giới nhận input; kiểm tra quy tắc nghiệp vụ tại nơi xử lý nghiệp vụ.
- Khi dùng Bean Validation, cần có dependency phù hợp trước khi thêm constraint và `@Valid`; dùng namespace `jakarta.validation` tương thích nền tảng hiện tại.
- Không chỉ dựa vào validation phía client. Trả lỗi đủ rõ để xác định field hoặc điều kiện không hợp lệ mà không lộ dữ liệu nhạy cảm.

## 8. Unit test và integration test

- Test dùng JUnit Jupiter theo test hiện có và công cụ do dependency test cung cấp; không trộn thêm test framework khi chưa cần.
- Unit test tập trung vào hành vi của một đơn vị code, không khởi động Spring context hoặc kết nối hệ thống ngoài nếu không cần.
- Mock dependency bên ngoài đơn vị đang kiểm tra khi thích hợp; không mock chính logic cần kiểm chứng.
- Dùng test slice khi chỉ cần kiểm tra một phần framework; dùng `@SpringBootTest` khi thực sự cần context ứng dụng và sự phối hợp giữa các thành phần.
- Đặt tên test thể hiện tình huống và kết quả mong đợi theo mẫu `should<ExpectedBehavior>When<Condition>`; tổ chức rõ Arrange, Act, Assert.
- Kiểm tra happy path, input không hợp lệ, trường hợp biên và lỗi quan trọng; assert hành vi, không chỉ assert object khác `null`.
- Test phải độc lập, lặp lại được và không phụ thuộc thứ tự. Integration test dùng môi trường và dữ liệu riêng, không dùng production.
- Giữ package test tương ứng production code. Quy ước mặc định dùng hậu tố `Tests` như file hiện có để Maven test discovery nhận diện; nếu chọn hậu tố `IT`, phải cấu hình lifecycle chạy integration test tương ứng.
- Dùng Maven Wrapper để kiểm tra: `./mvnw test` hoặc `.\mvnw.cmd test` trên Windows. Không khẳng định test pass nếu chưa chạy và xem kết quả.

## 9. Giữ code đơn giản và tránh duplicate

- Method và class có trách nhiệm rõ ràng; ưu tiên cách triển khai dễ đọc và dễ kiểm chứng.
- Tái sử dụng logic thực sự giống nhau về ý nghĩa; không gộp chỉ vì vài dòng code trông giống nhau.
- Chỉ tách abstraction khi giúp diễn đạt nghiệp vụ, giảm lặp đáng kể hoặc xử lý nhu cầu thay đổi đã thấy rõ.
- Tránh base class, generic framework, factory hoặc nhiều layer trung gian cho nhu cầu chưa tồn tại.
- Không thêm tính năng dự phòng, tối ưu hiệu năng hoặc cache khi chưa có yêu cầu hay bằng chứng cần thiết.
- Mỗi thay đổi giữ phạm vi nhỏ, bảo toàn hành vi không liên quan và có kiểm tra phù hợp với rủi ro thực tế.
