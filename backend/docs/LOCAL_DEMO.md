# Dữ liệu demo local

Script tạo một tài khoản Admin và một tài khoản Learner qua API đăng ký. Hai tài khoản phải dùng email có thể nhận thư xác thực. Mật khẩu ngẫu nhiên được lưu trong `backend/.env.seed-accounts`, file này đã bị Git bỏ qua.

## Chuẩn bị

1. Xác nhận PostgreSQL trong Docker Compose là database local dùng để thử nghiệm. Script sẽ ghi hai tài khoản và hai danh mục demo, đồng thời cấp role `ADMIN` cho tài khoản email đầu tiên.
2. Khởi động PostgreSQL, MinIO và backend theo [hướng dẫn chạy local](REAL_DATA_LOCAL_SETUP.md).
3. Cấu hình SMTP hoạt động trong `.env` để nhận thư xác thực. Không tắt SMTP khi seed vì đăng ký mới bắt buộc xác thực email.

## Tạo dữ liệu demo

Tại thư mục `backend`, chạy:

```powershell
.\scripts\Seed-LocalData.ps1 -ConfirmLocalTestDatabase
```

Script yêu cầu gõ `SEED LOCAL TEST DATABASE`, hỏi email cho Admin và Learner nếu chưa có file thông tin đăng nhập, rồi chờ bạn xác thực từng email. Sau đó script kiểm tra tài khoản đăng nhập được, xác nhận API và PostgreSQL đang thấy đúng hai ID, cấp role Admin cho tài khoản đầu tiên và tạo hai danh mục demo nếu chưa có.

Nếu script bị dừng giữa lúc xác thực email, mở thư đã nhận và xác thực trước khi chạy lại. Không xóa hoặc sửa volume để xử lý lỗi đăng ký.

## Đọc thông tin đăng nhập

Mở `backend/.env.seed-accounts` trên máy local để lấy mật khẩu. Không gửi file này qua chat hoặc commit vào Git. Script không in mật khẩu ra terminal.

Sau khi seed, đăng nhập ở `/login`. Tài khoản Admin vào `/admin`; tài khoản Learner gọi API quản trị phải nhận `403`.
