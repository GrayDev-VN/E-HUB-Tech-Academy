# EH-003 · Chạy Auth ở local

Khởi động PostgreSQL và MinIO theo cấu hình local của dự án. Từ thư mục `backend`, tạo khóa JWT cho phiên PowerShell rồi chạy ứng dụng.

```powershell
$jwtKeyBytes = New-Object byte[] 32
$jwtKeyGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtKeyGenerator.GetBytes($jwtKeyBytes)
$jwtKeyGenerator.Dispose()
$env:EHUB_JWT_SECRET_BASE64 = [Convert]::ToBase64String($jwtKeyBytes)
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

Khởi động lại với cùng khóa nếu cần giữ hiệu lực của token cũ. Mỗi môi trường dùng một khóa riêng và lưu bằng cấu hình bí mật của môi trường đó. Khi kiểm tra tích hợp, dùng PostgreSQL test tách biệt với dữ liệu thật.

| API | Dữ liệu gửi | Kết quả |
| --- | --- | --- |
| `POST /api/v1/auth/register` | `email`, `password`, `displayName` | `201` với tài khoản `LEARNER` |
| `POST /api/v1/auth/login` | `email`, `password` | `200` với `accessToken`, `tokenType`, `expiresIn` và `user` |
| `GET /api/v1/me` | Header `Authorization: Bearer <accessToken>` | `200` với thông tin người dùng |
| `POST /api/v1/auth/logout` | Header `Authorization: Bearer <accessToken>` | `200` với `loggedOut: true` |

Khi thử logout, gọi lại `/me` với token cũ và kiểm tra HTTP `401`. Dùng token `LEARNER` gọi `GET /api/v1/admin/categories` và kiểm tra HTTP `403`.

JWT có thời hạn 15 phút. Backend lấy trạng thái và role hiện tại từ database. Logout tăng `tokenVersion` để vô hiệu các token đã cấp trước đó.

## Request có JWT đi qua đâu?

```text
SecurityFilterChain (SecurityConfig)
  → BearerTokenAuthenticationFilter (Spring Security lấy token từ header)
  → JwtAuthenticationProvider
    → JwtDecoder (JwtConfig kiểm tra chữ ký, issuer và hạn token)
    → JwtAuthenticationConverter (kiểm tra User ACTIVE, tokenVersion, lấy role từ database)
  → SecurityContext
  → Quy tắc phân quyền trong SecurityConfig
  → Controller
```

`JwtService` cấp token lúc đăng nhập. `JwtLearnerProvider` đọc danh tính đã xác thực từ `SecurityContext` cho các luồng ghi danh, phòng học và bình luận. `SecurityErrorHandler` trả `401` hoặc `403` theo cấu trúc `ApiResponse`.

Khi debug, có thể đặt breakpoint ở `BearerTokenAuthenticationFilter#doFilterInternal`, sau đó vào `JwtAuthenticationConverter#convert` để xem bước lấy role hiện tại. Filter Bearer do Spring Security đăng ký qua `oauth2ResourceServer` trong `SecurityConfig`.

## Thử phân quyền với video khóa học

1. Dùng token `ADMIN` tạo danh mục qua `POST /api/v1/admin/categories`.
2. Gọi `POST /api/v1/admin/courses` bằng multipart. Part `metadata` là JSON chứa danh mục và thông tin khóa học. Part `video` là file MP4 hoặc WebM. Backend lưu file ở MinIO và ghi thông tin video kèm `objectKey` vào PostgreSQL.
3. Dùng token `LEARNER` đăng ký khóa miễn phí qua `POST /api/v1/courses/{id}/enroll`, rồi gọi `GET /api/v1/courses/{id}/learning`. Backend kiểm tra quyền học trước khi trả URL MinIO có hiệu lực 5 phút. Player tải từ URL đó.

Bucket dành cho video phải để riêng tư. Khi triển khai, endpoint dùng để ký URL cần truy cập được từ trình duyệt người học. Tạo khóa với video đầu tiên, rồi thêm video trong trang sửa khóa.

Admin dùng `GET /api/v1/admin/courses/{id}/videos` để lấy danh sách theo thứ tự và `POST /api/v1/admin/courses/{id}/videos` với part `file` để thêm một video vào cuối. API trả `201` với thông tin video đã lưu. `POST /api/v1/admin/courses/{id}/video` vẫn dùng để thay video chính.

## Chạy Admin với dữ liệu local

- Từ thư mục gốc, dùng `docker compose up -d postgres minio minio-init`. Service `minio-init` tạo bucket theo `MINIO_BUCKET` và đặt chính sách bucket riêng tư.
- Giữ `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_PORT`, `MINIO_ROOT_USER`, `MINIO_ROOT_PASSWORD`, `MINIO_API_PORT`, `MINIO_CONSOLE_PORT` và `MINIO_BUCKET` trong `.env`. Hai cổng MinIO có vai trò khác nhau. API ký URL trả về cổng API, còn trình duyệt quản trị MinIO dùng cổng Console.
- Backend cần `EHUB_JWT_SECRET_BASE64` như hướng dẫn đầu tài liệu. Nếu file hiện dùng tên `JWT_SECRET`, bổ sung biến đúng tên với khóa Base64 mới.
- Frontend Vite mặc định chuyển tiếp `/api` tới backend tại `localhost:8080`. Nếu dùng cổng khác, đặt `API_PROXY_TARGET` trước khi khởi động Vite. Khi triển khai, cấu hình reverse proxy cùng origin cho `/api`.
- Đăng ký trên UI tạo tài khoản `LEARNER`. Người vận hành database dev chỉ cấp role `ADMIN` cho tài khoản đã xác nhận. Ví dụ, thay email bên dưới bằng email tài khoản quản trị thật rồi chạy trên đúng database local/dev.

```sql
UPDATE users
SET role = 'ADMIN', token_version = token_version + 1
WHERE lower(email) = lower('admin-da-xac-nhan@example.invalid')
  AND status = 'ACTIVE'
  AND role = 'LEARNER';
```

Đăng nhập lại bằng tài khoản đó rồi mở `/admin`. Tạo danh mục trước, sau đó tạo khóa kèm video đầu tiên. Trong trang sửa khóa, mục **Thêm video bài học** nhận nhiều file MP4/WebM và gửi từng file theo thứ tự. Tại đó cũng có thể thay video chính, upload ảnh JPG/PNG/WebP hoặc thêm PDF. Giới hạn backend hiện là 7 MB mỗi tệp và 8 MB mỗi request.

Database đã được tạo bằng entity cũ có thể còn ràng buộc `ck_course_videos_main_only`. Áp dụng `V9__allow_multiple_course_videos.sql` trên database đích trước khi dùng tính năng. Migration giữ dữ liệu video cũ và giữ thứ tự không âm, duy nhất trong mỗi khóa.

## Email chào mừng qua Brevo SMTP

Đăng ký gửi email chào mừng sau khi database commit. Nếu SMTP lỗi, tài khoản vẫn sử dụng được. Khi chưa khai báo SMTP host hoặc địa chỉ gửi, backend bỏ qua email.

Thêm các giá trị sau vào `.env` local của backend hoặc cấu hình bí mật của môi trường chạy. Dùng SMTP login và SMTP key của Brevo cùng địa chỉ gửi đã được xác thực.

```dotenv

```

Các giá trị mặc định bật xác thực SMTP và STARTTLS. Khi dùng Mailpit chỉ trên máy local, trỏ host tới `localhost`, port `1025`, đặt địa chỉ gửi mẫu, cấu hình `EHUB_SMTP_AUTH=false` và `EHUB_SMTP_STARTTLS=false`. Giữ SMTP key trong cấu hình bí mật, không commit vào Git.
