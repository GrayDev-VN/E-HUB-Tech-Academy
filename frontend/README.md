# E-Hub Frontend

React + Vite, JavaScript. Giao diện đang chạy với dữ liệu mẫu; chưa kết nối backend.

## Chạy dự án

```sh
npm ci
npm run dev
```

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

## Kết nối Forum

Dùng biến môi trường tiến trình hoặc file .env.local của Vite để đặt VITE_FORUM_API_ENABLED=true và API_PROXY_TARGET trỏ đến backend local. Bỏ tùy chọn để giữ demo sẵn có. Các request dùng /api cùng origin, khi triển khai cần reverse proxy tương ứng.

VITE_LOCAL_LEARNER_ID chỉ giúp UI hiển thị thao tác của người dùng mock local. Không đặt secret trong biến VITE_. Backend tự lấy danh tính từ CurrentLearnerProvider và kiểm tra trạng thái/quyền tác giả, không nhận danh tính từ payload/header tự khai. Auth/JWT thật và UI quản trị taxonomy cần cơ chế chung của nhóm.

Forum dùng UUID từ API, phân trang/tìm kiếm/lọc trên server, tiêu đề 10–180 ký tự, nội dung 30–20000 và reply 1–5000 sau trim. Schema và fixture phục vụ kiểm tra ghi phải nằm trong database thử nghiệm riêng, Flyway tắt và ddl-auto=validate khi kiểm tra.
