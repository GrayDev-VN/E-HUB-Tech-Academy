# Chạy E-HUB với PostgreSQL và MinIO local

Môi trường này dùng PostgreSQL và MinIO thật trong Docker Compose. Ứng dụng không tự chạy Flyway. SQL schema được chạy thủ công theo thứ tự khi khởi tạo database rỗng.

## 1. Làm mới dữ liệu local test

Chỉ chạy lệnh xóa volume khi chắc chắn Compose đang trỏ tới dữ liệu test local. Lệnh này xóa toàn bộ database và object trong MinIO của project:

```powershell
cd E:\Project\E-HUB
docker compose down -v
docker compose up -d
docker compose ps
```

Chờ PostgreSQL healthy và MinIO chạy xong. `minio-init` tạo bucket riêng tư theo `MINIO_BUCKET` trong `.env`.

## 2. Tạo schema thủ công

Với database rỗng vừa tạo, mở PowerShell tại thư mục `backend` rồi chạy các file SQL theo thứ tự. Script dừng ngay nếu có lỗi:

```powershell
$dbUser = docker compose -f ..\docker-compose.yaml exec -T postgres printenv POSTGRES_USER
$dbName = docker compose -f ..\docker-compose.yaml exec -T postgres printenv POSTGRES_DB
$files = Get-ChildItem .\src\main\resources\db\manual\V*.sql | Sort-Object { [int]($_.Name -replace '^V(\d+).*$', '$1') }
foreach ($file in $files) {
  docker cp $file.FullName "ehub-postgres:/tmp/$($file.Name)"
  if ($LASTEXITCODE -ne 0) { throw "Không copy được $($file.Name)" }
  docker compose -f ..\docker-compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U $dbUser.Trim() -d $dbName.Trim() -f "/tmp/$($file.Name)"
  if ($LASTEXITCODE -ne 0) { throw "SQL lỗi tại $($file.Name)" }
}
```

## 3. Chạy backend và frontend

```powershell
cd E:\Project\E-HUB\backend
.\gradlew.bat bootRun
```

Mở PowerShell khác tại `frontend` và chạy `npm.cmd run dev`. Vite mặc định chuyển `/api` tới `http://localhost:8080`. Nếu backend chạy trên cổng 8081, đặt `$env:API_PROXY_TARGET = 'http://localhost:8081'` trong terminal frontend trước khi chạy Vite.

### Email đăng ký và hỗ trợ

Nếu local đã có schema V1–V14, áp dụng V15, V16 và V17 theo thứ tự bằng lệnh trong mục 2. Nếu đã có V16, chỉ cần V17. Sau đó khởi động lại backend. V17 đặt trạng thái mặc định của tài khoản mới là chưa xác thực và giữ trạng thái của các dòng đã có.

Thêm cấu hình vào `.env` mà backend đọc:

```properties
SPRING_MAIL_HOST=smtp-relay.brevo.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<SMTP login từ Brevo>
SPRING_MAIL_PASSWORD=<SMTP key từ Brevo>
EHUB_MAIL_FROM=<email người gửi đã cấu hình trong Brevo>
EHUB_SUPPORT_EMAIL=<email nhận yêu cầu hỗ trợ>
EHUB_FRONTEND_URL=http://localhost:5173
```

Đăng ký tại `/register` bằng một địa chỉ có thể mở hộp thư. Bấm **Xác nhận email** trong thư. E-HUB xử lý xác thực và đưa bạn thẳng đến `/login`. Để tạo dữ liệu demo và cấp role `ADMIN` cho tài khoản test đầu tiên, làm theo [hướng dẫn seed local](LOCAL_DEMO.md). Script yêu cầu xác nhận database local test, không chạy tự động khi khởi động backend.

## 4. Video thật trên MinIO

1. Đăng nhập Admin, mở **Khóa học → Tạo khóa học**. Điền tên khóa, slug (ví dụ `spring-boot-nhap-mon`), danh mục, mô tả và nội dung học.
2. Chọn ảnh bìa JPG, PNG hoặc WebP (tối đa 7 MB), điền tên video đầu tiên, chọn một tệp MP4 hoặc WebM, rồi bấm **Tạo khóa học**. Khóa mới hiện **Miễn phí · 0 ₫** và lên catalog với ảnh bìa sau khi lưu thành công.
3. Mở lại trang chỉnh sửa khóa học. Dùng **Thêm video bài học** để tải các video tiếp theo theo thứ tự mong muốn. Từ đây cũng có thể cập nhật ảnh bìa, thay video chính hoặc thêm tài liệu PDF.
4. Mở catalog bằng tài khoản Learner, vào khóa, ghi danh miễn phí và thử phát video, gửi bình luận. Trong PostgreSQL, dữ liệu khóa nằm ở `courses`, còn `course_videos` lưu object key, kích thước, định dạng và vị trí. Tệp video nằm trong bucket private `ehub-media`.

Giới hạn tải mặc định là 512 MB mỗi tệp. Nếu backend chạy với giới hạn khác, kiểm tra `EHUB_UPLOAD_MAX_FILE_SIZE` và `EHUB_UPLOAD_MAX_REQUEST_SIZE`.

### Cài đặt và quên mật khẩu

Admin mở **Cài đặt** để bật/tắt email chào mừng và chọn thời hạn của link đặt lại mật khẩu mới (15–60 phút). Các lựa chọn được lưu trong `app_settings`.

Từ đăng nhập, chọn **Quên mật khẩu**, nhập email đã xác thực, mở link trong thư và đặt mật khẩu mới. Link dùng một lần. Đổi mật khẩu thành công sẽ vô hiệu hóa access token và refresh token cũ.

## 5. Xác nhận

- `docker compose ps` hiển thị PostgreSQL healthy và MinIO running.
- `bootRun` khởi động qua bước Hibernate schema validation.
- Bucket hiện trong MinIO Console và object video xuất hiện sau khi upload.
- Không chạy integration test trên database dùng hàng ngày.

## 6. Database riêng cho integration test

Các integration test dùng database `ehub_refactor_test`, không dùng database `ehub`. Tạo database test một lần:

```powershell
$dbUser = docker compose -f ..\docker-compose.yaml exec -T postgres printenv POSTGRES_USER
docker compose -f ..\docker-compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U $dbUser.Trim() -d postgres -c "CREATE DATABASE ehub_refactor_test"
```

Tạo schema bằng các SQL thủ công V1–V18, giữ nguyên database `ehub`:

```powershell
$dbUser = docker compose -f ..\docker-compose.yaml exec -T postgres printenv POSTGRES_USER
$files = Get-ChildItem .\src\main\resources\db\manual\V*.sql | Sort-Object { [int]($_.Name -replace '^V(\d+).*$', '$1') }
foreach ($file in $files) {
  docker cp $file.FullName "ehub-postgres:/tmp/$($file.Name)"
  if ($LASTEXITCODE -ne 0) { throw "Không copy được $($file.Name)" }
  docker compose -f ..\docker-compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U $dbUser.Trim() -d ehub_refactor_test -f "/tmp/$($file.Name)"
  if ($LASTEXITCODE -ne 0) { throw "SQL lỗi tại $($file.Name)" }
}
```

Trỏ riêng tiến trình test vào DB này rồi chạy Auth và CourseComment integration test:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/ehub_refactor_test'
try {
  .\gradlew.bat test --tests com.ehub.controller.user.AuthFlowIntegrationTest --tests com.ehub.community.CourseCommentWriteIntegrationTest --tests com.ehub.service.learning.LearningDataIntegrationTest
} finally {
  Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
}
```

Không chạy các lớp này nếu chưa xác nhận datasource trỏ tới `ehub_refactor_test`. `LearningDataIntegrationTest` kiểm tra cả SecurityFilterChain, notes và review qua HTTP. Test MinIO `CatalogMediaIntegrationTest` cần thêm `EHUB_MEDIA_TEST_VIDEO` trỏ tới video test và `MINIO_BUCKET` riêng bắt đầu bằng `ehub-media-test-`; test sẽ tạo rồi xóa bucket riêng đó. Không dùng bucket khóa học đang dùng thật.

