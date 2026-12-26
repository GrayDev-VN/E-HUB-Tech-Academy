# Cấu hình thanh toán PayOS

Backend tạo payment link VietQR và xác nhận đơn bằng webhook có chữ ký. Return URL chỉ phục vụ hiển thị kết quả; frontend phải đọc lại trạng thái đơn từ API.

Với database đã có V17, áp dụng file `src/main/resources/db/manual/V18__add_payos_checkout_fields.sql` một lần rồi khởi động lại backend. Làm theo cách chạy SQL thủ công trong [hướng dẫn local](REAL_DATA_LOCAL_SETUP.md). Có thể giữ `PAYOS_ENABLED=false` để chạy catalog, giỏ hàng và tạo đơn trước khi có tài khoản PayOS.

## Biến môi trường

Điền vào `.env` local, không commit giá trị thật:

```dotenv
PAYOS_ENABLED=true
PAYOS_CLIENT_ID=...
PAYOS_API_KEY=...
PAYOS_CHECKSUM_KEY=...
PAYOS_PAYOUT_CHECKSUM_KEY=...
PAYOS_RETURN_URL=https://<domain>/payment/return
PAYOS_CANCEL_URL=https://<domain>/payment/cancel
```

Payment link dùng `PAYOS_CHECKSUM_KEY`; payout hoàn tiền và webhook payout dùng `PAYOS_PAYOUT_CHECKSUM_KEY`. Payout đòi hỏi kênh chi PayOS đã được kích hoạt. Nếu chỉ chạy checkout, có thể để trống payout key; admin duyệt refund sẽ không gọi được payout.

Trong PayOS dashboard, cấu hình webhook thanh toán tới `https://<domain>/api/v1/payments/callback`. Webhook payout cần được cấu hình tới `https://<domain>/api/v1/refunds/callback` theo thiết lập kênh chi. Hai URL phải truy cập được từ internet qua HTTPS; `localhost` chỉ dùng cho return/cancel trong phát triển, không nhận được webhook PayOS.

## Luồng API

1. `GET /api/v1/me/cart`, `POST /api/v1/me/cart/items`, `DELETE /api/v1/me/cart/items/{itemId}`.
2. `POST /api/v1/orders` với `{"courseIds":["<uuid>"]}`. Backend lấy giá hiện tại từ PostgreSQL và lưu snapshot.
3. `POST /api/v1/orders/{orderId}/payments` trả checkout URL và chuỗi VietQR. Frontend mở trang PayOS để quét QR. Khi quay về, frontend dùng `orderId` gắn sẵn vào return/cancel URL để đọc lại đơn.
4. PayOS gọi webhook; chỉ callback hợp lệ mới đổi đơn sang `PAID` và cấp enrollment.
5. Admin xem `GET /api/v1/admin/orders` và `GET /api/v1/admin/transactions`.
6. Refund: học viên gọi `POST /api/v1/orders/{orderId}/refunds` kèm order item IDs, lý do và thông tin tài khoản nhận; admin duyệt thì hệ thống tạo payout PayOS. Enrollment chỉ bị thu hồi khi trạng thái payout là thành công.

Course mặc định vẫn là `FREE`. Admin tạo course có thể gửi thêm `type: "PAID"` và `price` (VND); cập nhật dùng `PATCH /api/v1/admin/courses/{id}` với cùng hai trường. Giá free bắt buộc bằng 0; giá paid phải lớn hơn 0.

PayOS không có môi trường sandbox. Unit test payment chỉ ký payload giả với test key, không gọi PayOS. Để chạy giao dịch thật, cần người quản trị tự cấu hình credentials, webhook công khai và bật `PAYOS_ENABLED`.
