# Chạy E-HUB với PostgreSQL và MinIO local

Môi trường này dùng PostgreSQL và MinIO thật trong Docker Compose. Ứng dụng không tự chạy Flyway. SQL schema được chạy thủ công theo thứ tự khi khởi tạo database rỗng.

## 1. Khởi động môi trường local

```powershell
cd E:\Project\E-HUB
docker compose up -d
docker compose ps
```

Chờ PostgreSQL healthy và MinIO chạy xong. `minio-init` tạo bucket riêng tư theo `MINIO_BUCKET` trong `.env`.

Nếu chủ động làm lại môi trường test từ đầu, `docker compose down -v` xóa toàn bộ database và object MinIO của project. Chỉ dùng lệnh này với dữ liệu test có thể bỏ. Database đang dùng được nâng cấp theo các file SQL còn thiếu ở mục 2.

Trong MinIO Console, mở bucket `ehub-media` rồi vào `courses/<slug-khóa-học>/<UUID-khóa-học>/`.
File của khóa nằm trong các thư mục `video/`, `thumbnail/` và `attachments/`.
Ví dụ, `courses/spring-boot-nhap-mon/<UUID>/video/<UUID-file>.mp4`.
Admin E-HUB tự tạo đường dẫn và lưu object key vào PostgreSQL. Nếu đổi slug sau khi khóa có ảnh bìa trong cấu trúc này, backend tiếp tục lưu file vào thư mục đã tạo cho khóa.
Khi cập nhật media, backend tải file mới lên MinIO trước, rồi khóa dòng khóa học trong lúc ghi PostgreSQL. File bị thay chỉ được xóa sau khi giao dịch ghi dữ liệu thành công. Nếu tải file hoặc ghi dữ liệu lỗi, backend thử dọn file mới và ghi log nếu MinIO chưa xóa được.

Phòng học gọi `GET /api/v1/courses/{id}/learning?includePlaybackUrls=false` để lấy danh sách video và tài liệu. Khi chọn video hoặc cần tải lại URL hết hạn, trình phát gọi `GET /api/v1/courses/{id}/video-access?courseVideoId={videoId}`. URL ký có hiệu lực 5 phút. Mỗi lần cấp lại, backend kiểm tra quyền học hiện tại.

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

Sau V20, áp dụng [V21](../src/main/resources/db/manual/V21__track_support_email.sql) một lần theo mục 2 rồi khởi động lại backend. Các yêu cầu cũ được giữ nguyên và có trạng thái `UNKNOWN`. Hệ thống không tự gửi lại các yêu cầu này.

Với bản thanh toán mới, áp dụng tiếp [V22](../src/main/resources/db/manual/V22__payment_reconciliation.sql) một lần sau V21. Bản này lưu mã đơn riêng cho mỗi lần tạo link và bổ sung nhật ký đối soát. Không chạy lại V1–V21 nếu database đã có đủ. Xem [hướng dẫn EC2](EC2.md) khi chuyển sang máy chủ.

Khi gửi biểu mẫu, HTTP 201 xác nhận yêu cầu đã được lưu. Backend gửi thư sau khi PostgreSQL lưu thành công. Vào **Admin → Thông báo → Làm mới** để xem kết quả mới nhất.

- `PENDING` và `SENDING` lần lượt là đang chờ và đang gửi.
- `ACCEPTED` nghĩa là máy chủ SMTP đã tiếp nhận thư. Việc chuyển thư đến hộp thư người nhận còn phụ thuộc nhà cung cấp.
- `RETRYING` chờ lần thử tiếp theo sau 1 phút, rồi 5 phút. Backend kiểm tra hàng đợi mỗi 15 giây. Mỗi yêu cầu mới có tối đa 3 lần gửi tự động tính cả lần đầu.
- `FAILED` cần kiểm tra cấu hình hoặc dịch vụ mail. `UNKNOWN` cũng có thể xảy ra nếu backend bị gián đoạn khi gửi quá 5 phút. Kiểm tra nhật ký Brevo trước khi gửi lại để tránh trùng thư.

Chỉ admin được gửi lại khi trạng thái là `FAILED` hoặc `UNKNOWN`. Nút **Gửi lại email** gọi `POST /api/v1/admin/support-requests/{id}/resend?expectedAttempts=N` với số lần đã gửi hiện tại. Backend trả HTTP 409 nếu yêu cầu đã được xử lý ở tab khác. Gửi lại không tạo thêm yêu cầu hỗ trợ và không đổi trạng thái đã đọc.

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

Nếu database đã có V18, chạy riêng [V19](../src/main/resources/db/manual/V19__add_pending_email_change.sql) theo cách ở mục 2 rồi khởi động lại backend. V19 thêm thông tin yêu cầu đổi email, giữ dữ liệu tài khoản đang có. Khi đổi email trong hồ sơ, địa chỉ đang dùng vẫn đăng nhập được đến khi người dùng bấm nút xác nhận trong thư gửi tới địa chỉ mới. Khi xác nhận thành công, người dùng đăng nhập lại bằng địa chỉ mới.

### Bình luận trong phòng học

Sau V19, chạy [V20](../src/main/resources/db/manual/V20__track_course_comment_moderator.sql) theo mục 2 trước khi khởi động backend. Cột `course_comments.moderator_id` ghi nhận quản trị viên nếu lần sửa gần nhất do Admin thực hiện trên bài học viên. Tác giả gốc được giữ nguyên.

Admin đang hoạt động có thể bình luận và trả lời mà không cần ghi danh, sửa bài của mình hoặc học viên và chỉ xóa bài của mình. Học viên cần ghi danh còn hiệu lực và chỉ được sửa, xóa bài của mình.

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

## 6. Chạy toàn bộ backend test

Khởi động PostgreSQL và MinIO bằng Docker Compose local. Từ thư mục `backend`, truyền đường dẫn tới một video WebM dành cho kiểm thử:

```powershell
.\scripts\Test-Local.ps1 -VideoFile 'C:\test-media\sample.webm'
```

Script tạo database `ehub_refactor_test_<id>`, áp dụng toàn bộ SQL thủ công theo thứ tự và chạy Gradle. Các bài kiểm thử media tạo bucket `ehub-media-test-<id>`. Script cấp khóa JWT ngẫu nhiên cho lần chạy, dùng SMTP loopback và tắt PayOS. Database và bucket tạm được dọn sau kiểm thử. Báo cáo Gradle nằm tại `backend/build/reports/tests/test/index.html`.

Khi chạy test trực tiếp, Spring kiểm tra tên database trước khi tạo kết nối. Các integration test chấp nhận `ehub_refactor_test` hoặc database có hậu tố dành cho test.

