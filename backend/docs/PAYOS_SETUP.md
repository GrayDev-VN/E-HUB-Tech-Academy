# Cấu hình thanh toán PayOS

Backend tạo payment link VietQR và xác nhận đơn bằng webhook có chữ ký. Return URL chỉ phục vụ hiển thị kết quả; frontend phải đọc lại trạng thái đơn từ API.

Áp dụng SQL thủ công đến V22 trước khi khởi động backend theo [hướng dẫn local](REAL_DATA_LOCAL_SETUP.md). Có thể giữ `PAYOS_ENABLED=false` để chạy catalog, giỏ hàng và tạo đơn trước khi có tài khoản payOS.

## Biến môi trường

Điền vào `.env` local, không commit giá trị thật:

```dotenv
PAYOS_ENABLED=true
PAYOS_CHECKOUT_ENABLED=false
PAYOS_CLIENT_ID=...
PAYOS_API_KEY=...
PAYOS_CHECKSUM_KEY=...
PAYOS_PAYOUT_CHECKSUM_KEY=...
PAYOS_RETURN_URL=https://<domain>/payment/return
PAYOS_CANCEL_URL=https://<domain>/payment/cancel
```

Payment link dùng `PAYOS_CHECKSUM_KEY`; payout hoàn tiền và webhook payout dùng `PAYOS_PAYOUT_CHECKSUM_KEY`. Payout đòi hỏi kênh chi PayOS đã được kích hoạt. Nếu chỉ chạy checkout, có thể để trống payout key; admin duyệt refund sẽ không gọi được payout.

Trên dashboard payOS, cấu hình webhook thu tại `https://<domain>/api/v1/payments/callback`. Bật PAYOS_ENABLED và giữ PAYOS_CHECKOUT_ENABLED=false trong lúc xác nhận URL. Mẫu có chữ ký hợp lệ được xác nhận mà không sinh đơn hoặc quyền học. Chỉ mở PAYOS_CHECKOUT_ENABLED=true khi sẵn sàng tạo link thật. Khi đóng checkout, các link cũ vẫn có thể được thanh toán. Tiếp tục nhận callback để xử lý giao dịch đã phát sinh.

Endpoint dự kiến cho kênh chi là `/api/v1/refunds/callback`. Cần xác nhận cơ chế gửi và cấu trúc dữ liệu của kênh đang dùng. Với lệnh PROCESSING, dùng **Kiểm tra lệnh chi** ở Admin để tra cứu theo referenceId. Hệ thống chỉ thu hồi quyền sau khi đối chiếu đúng một giao dịch chi thành công, số tiền, ngân hàng và tài khoản. Kết quả chưa rõ cần được kiểm tra trên kênh chi trước khi quyết định tiếp. Không tạo lệnh chi thứ hai khi mất phản hồi. [API payOS](https://payos.vn/docs/api/).

Các API danh sách đơn, hoàn tiền và giao dịch trả về `result.items`, `page`, `size`, `totalElements`, `totalPages`. Triển khai đồng thời frontend và backend.

**Đối soát** — `POST /api/v1/orders/{id}/check-payment` kiểm tra link của chủ đơn hoặc Admin. Nếu payOS đã nhận tiền mà thiếu callback, đơn sẽ hiện cảnh báo. Admin kiểm tra `GET /api/v1/admin/payment-exceptions` và đối chiếu với nhà cung cấp. Đây là nhật ký lịch sử. Khi webhook hợp lệ đến sau đó, kiểm tra lại trạng thái đơn hiện tại. Không tự đổi trạng thái đơn chỉ dựa trên redirect.

## Luồng API

1. `GET /api/v1/me/cart`, `POST /api/v1/me/cart/items`, `DELETE /api/v1/me/cart/items/{itemId}`.
2. `POST /api/v1/orders` với `{"courseIds":["<uuid>"]}`. Backend lấy giá hiện tại từ PostgreSQL và lưu snapshot.
3. `POST /api/v1/orders/{orderId}/payments` trả checkout URL và chuỗi VietQR. Frontend mở trang PayOS để quét QR. Khi quay về, frontend dùng `orderId` gắn sẵn vào return/cancel URL để đọc lại đơn.
4. PayOS gọi webhook; chỉ callback hợp lệ mới đổi đơn sang `PAID` và cấp enrollment.
5. Admin xem `GET /api/v1/admin/orders` và `GET /api/v1/admin/transactions`.
6. Refund: học viên gọi `POST /api/v1/orders/{orderId}/refunds` kèm order item IDs, lý do và thông tin tài khoản nhận; admin duyệt thì hệ thống tạo payout PayOS. Enrollment chỉ bị thu hồi khi trạng thái payout là thành công.

Course mặc định vẫn là `FREE`. Admin tạo course có thể gửi thêm `type: "PAID"` và `price` (VND); cập nhật dùng `PATCH /api/v1/admin/courses/{id}` với cùng hai trường. Giá free bắt buộc bằng 0; giá paid phải lớn hơn 0.

PayOS không có môi trường sandbox. Unit test payment chỉ ký payload giả với test key, không gọi PayOS. Để chạy giao dịch thật, cần người quản trị tự cấu hình credentials, webhook công khai và bật `PAYOS_ENABLED`.
