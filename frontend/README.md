# E-Hub Frontend

React + Vite, JavaScript. Giao diện dùng dữ liệu mẫu. Bình luận khóa học có thể kết nối backend bằng UUID khóa học.

## Chạy dự án

```sh
npm ci
npm run dev
```

Nếu npm run dev báo frontend đã chạy, mở URL được in ra để dùng server hiện tại. Muốn khởi động lại, nhấn Ctrl+C trong terminal đang chạy Vite rồi chạy lại lệnh. Không thêm --bypass-lock vì có thể tạo nhiều dev server cho cùng dự án.

Trên Windows PowerShell, dùng `npm.cmd` nếu execution policy chặn `npm.ps1`.

```sh
npm run check         # Kiểm tra kiến trúc, format, lint, test, render và build
npm test              # Unit tests
npm run test:render   # Kiểm tra render các màn hình với dữ liệu mẫu
npm run format        # Định dạng code
npm run preview       # Xem bản build cục bộ
```

## Cấu trúc

```text
src/
  app/                 # Khởi động, router, provider và điều phối modal tài khoản
  features/
    auth/              # Đăng nhập, đăng ký, khôi phục mật khẩu
    home/              # Trang chủ
    courses/           # Danh sách và chi tiết khóa học
    checkout/          # Thanh toán và xác nhận mẫu
    learning/          # Phòng học, ghi chú, đánh giá
    forum/             # Diễn đàn, soạn thảo và thảo luận
  components/
    layout/            # Header, Footer
    course/            # CourseCard, CourseArtwork dùng ở nhiều chức năng
    ui/                # Dialog, Toast, loading, xác nhận xóa
    editor/            # MarkdownEditor, SafeMarkdown
    discussion/        # Luồng trả lời dùng chung
  services/            # Ranh giới truy cập dữ liệu; hiện là adapter dữ liệu mẫu
  mocks/               # Fixture; chỉ service được đọc trực tiếp
  hooks/               # Hook dùng chung, không phụ thuộc một chức năng
  lib/                 # Route helpers, tìm kiếm, định dạng, validation thuần
  styles/              # CSS nền và các kiểu dùng chung
  assets/
  main.jsx
```

Đây là Vite SPA. `app/` không sử dụng quy ước `page.jsx`/`layout.jsx` của Next.js.

Đọc [hướng dẫn kiến trúc](docs/architecture.md) để biết thêm màn hình ở đâu và cách thêm tính năng.

## Các luồng đã có

| Màn hình                     | Đường dẫn                                                 |
| ---------------------------- | --------------------------------------------------------- |
| Trang chủ                    | `/`                                                       |
| Danh sách, chi tiết khóa học | `/courses`, `/courses/:id`                                |
| Thanh toán, xác nhận mẫu     | `/checkout/:id`, `/checkout/:id/confirmation`             |
| Phòng học mẫu                | `/learn/:id?video=...`                                    |
| Diễn đàn                     | `/forum`                                                  |
| Tạo, xem, sửa thảo luận      | `/forum/new`, `/forum/posts/:id`, `/forum/posts/:id/edit` |
| Đặt lại mật khẩu             | `/reset-password?token=...`                               |

Đăng nhập, đăng ký và quên mật khẩu mở qua modal như giao diện đã thống nhất.
Khi đưa Vite SPA lên hosting, cấu hình fallback các đường dẫn frontend về `index.html`.

## Giới hạn của bản xem trước

- Các thao tác viết bài, trả lời, ghi chú và đánh giá chỉ giữ trong bộ nhớ của phiên mở trang. Reload sẽ đặt lại.
- Player có chế độ mô phỏng khi chưa có URL video. Danh sách video phẳng, không chia chương.
- Không phát sinh đăng nhập thật, ghi danh, giao dịch hoặc quyền học thật.
- Mã QR, ngân hàng, voucher và biên lai là giao diện minh họa.
- Việc kiểm tra tác giả ở frontend phục vụ bản mẫu; quyền truy cập thật phải được BE xác minh khi tích hợp.

## Bình luận khóa học

Luồng bình luận gọi năm route dưới /api/v1/courses/{courseId}/comments khi trang học dùng UUID thật. Giới hạn là 1–2000 ký tự sau trim. Forum giữ dữ liệu demo và giới hạn 5000 ký tự.

Cấu hình local bằng biến môi trường tiến trình hoặc frontend/.env.local theo cơ chế Vite. File cấu hình cá nhân được Git bỏ qua.

- API_PROXY_TARGET là địa chỉ backend cho proxy /api của Vite dev server, mặc định http://localhost:8080. Khi triển khai frontend, cấu hình reverse proxy /api cùng origin.
- VITE_PREVIEW_COURSE_ID là UUID khóa học có thật để mở /learn/<UUID> với phần trình bày và video demo. Đây là lựa chọn phục vụ kiểm tra bình luận khi catalog chưa tích hợp. Bỏ trống để giữ catalog demo.
- VITE_LOCAL_LEARNER_ID là UUID của CurrentLearnerProvider local, chỉ dùng hiển thị nút sửa/xóa của tác giả. Backend tự lấy danh tính từ provider chung và kiểm tra enrollment/quyền tác giả. Không gửi danh tính này qua header hoặc body.

Backend dùng cấu hình datasource hiện có và profile local. Chỉ chạy kiểm tra ghi trên database thử nghiệm riêng đã có schema/fixture, với Flyway tắt và ddl-auto=validate. Không có UUID, tên database hay credential thử nghiệm mặc định trong frontend.

Các biến VITE_ được công khai trong bundle, chỉ chứa định danh và cấu hình không nhạy cảm. Không đặt mật khẩu hoặc secret trong các biến này. Kiểm tra tích hợp hiện dùng mock local, chưa xác minh JWT thật.

## Admin preview

Mở `/admin` khi chạy Vite. Các màn gồm dashboard, categories, courses (new/detail), media, taxonomy (topics/tags), users (list/detail), orders, refunds, notifications và settings.

Đây là bản xem trước công khai dùng fixture riêng, chưa có xác thực ADMIN hoặc HTTP adapter. Không dùng để quản trị dữ liệu thật. Dữ liệu giữ khi chuyển màn trong Admin, đặt lại khi tải trang hoặc rời Admin. Chọn file chỉ kiểm tra loại/đuôi/dung lượng (7 MB theo backend hiện tại), chưa lưu nội dung file hoặc upload MinIO. Form tạo khóa chỉ hỗ trợ FREE; không có draft/publish, AuditLog hoặc moderation. Duyệt refund không mô phỏng callback SUCCESS hoặc thu hồi quyền học. Email settings là đề xuất UI, cần khớp allowlist backend trước tích hợp.

Auth/principal, database riêng, signed video URL và payment sandbox là các bước tích hợp tiếp theo; chưa được triển khai bởi phần Admin preview. Trước khi nối API thật cần guard ADMIN và xử lý 401/403 tại backend lẫn frontend. Các thao tác mẫu không gọi API dù backend đang chạy.
