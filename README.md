# E-HUB Tech Academy

Nền tảng học công nghệ trực tuyến. Repository gồm backend Spring Boot, frontend React/Vite và PostgreSQL/MinIO chạy local qua Docker Compose.

## Yêu cầu

- JDK 17
- Node.js và npm
- Docker Desktop với Docker Compose
- Tài khoản SMTP có thể nhận/gửi email nếu muốn thử đăng ký xác thực, đặt lại mật khẩu hoặc hỗ trợ

## Chạy local

1. Tạo file cấu hình local từ mẫu ở root repository:

   ```powershell
   Copy-Item .env.example .env
   ```

   Chỉ dùng `.env` cho máy local. Không commit thông tin SMTP hoặc mật khẩu thật.

2. Khởi động PostgreSQL và MinIO:

   ```powershell
   docker compose up -d
   docker compose ps
   ```

   MinIO khởi tạo bucket private theo `MINIO_BUCKET`. Console mặc định ở `http://localhost:9001`.

3. Tạo schema PostgreSQL rỗng bằng các file SQL thủ công trong `backend/src/main/resources/db/manual`, theo thứ tự phiên bản. Dự án không chạy Flyway và Hibernate chỉ kiểm tra schema (`ddl-auto: validate`). Hướng dẫn có script PowerShell tại [backend/docs/REAL_DATA_LOCAL_SETUP.md](backend/docs/REAL_DATA_LOCAL_SETUP.md).

4. Chạy backend và frontend ở hai terminal:

   ```powershell
   cd backend
   .\gradlew.bat bootRun
   ```

   ```powershell
   cd frontend
   npm.cmd run dev
   ```

   Backend mặc định chạy ở `http://localhost:8080`; Vite chạy ở `http://localhost:5173` và proxy `/api` sang backend.

5. Tạo tài khoản local có thể nhận email và cấp quyền admin cho tài khoản demo đầu tiên bằng [hướng dẫn seed](backend/docs/LOCAL_DEMO.md). Seed yêu cầu xác nhận rõ database local test và xác minh email trước khi cấp role.

## Cấu hình chính

Các biến cần thiết cho Compose và Spring nằm trong [.env.example](.env.example). Các giá trị mẫu chỉ dành cho local. Cấu hình email dùng SMTP host/port/login/key; `EHUB_MAIL_FROM` phải là sender đã xác minh với nhà cung cấp. `EHUB_SUPPORT_EMAIL` là địa chỉ nhận yêu cầu hỗ trợ.

## Kiểm tra

```powershell
cd backend
.\gradlew.bat compileJava
.\gradlew.bat test
```

`test` có các bài kiểm tra service thuần và integration test. Trước khi chạy integration test, hãy đọc cấu hình test để bảo đảm chúng trỏ tới database test riêng, không phải database đang dùng.

```powershell
cd frontend
npm.cmd run lint
npm.cmd run build
```

## API và phạm vi

API dùng `/api/v1`, `ApiResponse` cho response thông thường và role cố định `ADMIN` / `LEARNER`; backend kiểm tra role, trạng thái user và ownership. Health endpoint chỉ báo ứng dụng đã khởi động, không thay thế kiểm tra PostgreSQL hoặc MinIO.

WBS v11 định nghĩa 83 endpoint core. Một số route commerce đang deferred theo quyết định phạm vi: orders (`POST /api/v1/orders`, `GET /api/v1/me/orders`, `GET /api/v1/orders/{id}`), payments/refunds, cart (`GET /api/v1/me/cart`, `POST /api/v1/me/cart/items`, `DELETE /api/v1/me/cart/items/{itemId}`, `DELETE /api/v1/me/cart/items`) và admin transactions (`GET /api/v1/admin/transactions`). Không coi các route này đã triển khai.

Bốn route moderation nằm sau core và chưa triển khai: `POST /api/v1/reports`, `GET /api/v1/admin/reports`, `POST /api/v1/admin/reports/{id}/resolve`, `POST /api/v1/admin/moderation-actions`. API thực tế có thể có endpoint bổ sung như xác thực email, avatar và hỗ trợ.

## Tài liệu

- [Chạy PostgreSQL, MinIO, email và upload video local](backend/docs/REAL_DATA_LOCAL_SETUP.md)
- [Tạo tài khoản demo an toàn](backend/docs/LOCAL_DEMO.md)