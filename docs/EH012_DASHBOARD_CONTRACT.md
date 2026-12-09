# EH-012: Dashboard DTO và query contract

## Phạm vi

Tài liệu này chốt hợp đồng (contract) cho endpoint dashboard admin: DTO, quy tắc
kỳ thống kê, định nghĩa từng chỉ số, và kế hoạch truy vấn ở mức thiết kế.

EH-012 chỉ gồm `DashboardResponse` (DTO). Chưa có controller, service, repository
hay query thật. Không có endpoint nào trả số 0 giả. Truy vấn thật làm ở EH-024, sau khi
Order/Payment entity tồn tại.

Nguồn schema: `backend/src/main/resources/db/migration/V1`–`V5`. Chỗ lệch giữa AC/ClassDiagram và
migration được ghi rõ ở mục "Cột cần xác nhận".

## Endpoint

`GET /api/v1/admin/dashboard?from={ISO-8601}&to={ISO-8601}`

- Quyền: `ADMIN` (role từ DB, theo quy ước Auth của Leader).
- Thành công: `200`, body `ApiResponse<DashboardResponse>`.
- Lỗi:
  - `401`: thiếu, sai hoặc hết hạn token.
  - `403`: user không phải `ADMIN`.
  - `400`: kỳ thống kê không hợp lệ (xem quy tắc kỳ bên dưới).
- Lưu ý: `ErrorCode` cho lỗi 400 chưa được thêm ở EH-012 vì `ErrorCode` là file dùng chung do Leader
  quản lý. EH-024 sẽ thêm.

## Quy tắc kỳ thống kê (period)

- `from`, `to`: ISO-8601 UTC, ví dụ `2026-11-01T00:00:00Z`.
- Khoảng là nửa mở `[from, to)`.
- Bắt buộc `from < to`. Vi phạm thì trả `400`.
- Cả hai tham số đều tùy chọn. Nếu thiếu cả hai: `to = now` (UTC), `from = now - 30 ngày`.
- Chỉ truyền một trong hai: trả `400`. **Giả định, cần Leader xác nhận** (AC chỉ nói mặc định 30 ngày).
  Phương án thay thế: thiếu `to` thì `to = now`; thiếu `from` thì `from = to - 30 ngày`.

## Định nghĩa chỉ số

| Chỉ số | Bảng nguồn | Cột thời gian | Điều kiện | Ghi chú |
|---|---|---|---|---|
| `counts.users` | `users` | `created_at` | trong `[from, to)` | Mọi role, mọi status |
| `counts.courses` | `courses` | `created_at` | trong `[from, to)` | |
| `counts.enrollments` | `enrollments` | `enrolled_at` | trong `[from, to)` | Mọi status |
| `counts.activeEnrollments` | `enrollments` | `enrolled_at` | `status = 'ACTIVE'` (hiện tại) | Chỉ đếm enrollment tạo trong kỳ |
| `counts.orders` | `orders` | `created_at` | trong `[from, to)` | Mọi status (PENDING, PAID, CANCELLED). Giả định, cần team xác nhận |
| `revenue.gross` | `payments` | `paid_at` | `status = 'SUCCESS'` | Tổng `amount` |
| `revenue.refund` | `refunds` | `provider_completed_at` | `status = 'SUCCESS'` | Tổng `amount` |
| `revenue.net` | — | — | `gross - refund` | |
| `revenue.currency` | — | — | luôn `"VND"` | |

Quy tắc chung: đơn `PENDING` không bao giờ tính vào doanh thu. Chỉ `payments.status = 'SUCCESS'`
mới tính gross.

`activeEnrollments` là trạng thái hiện tại, không phải trạng thái tại thời điểm `to`.
Đây là chủ ý theo định nghĩa đã chốt, nhưng cần nhớ khi đọc số liệu lịch sử.

`gross` gom theo `paid_at`, `refund` gom theo thời điểm hoàn tất. Một refund có thể rơi vào kỳ sau kỳ
của khoản thanh toán gốc, nên trong một kỳ `refund` có thể lớn hơn `gross` và `net` âm. Đây là đúng định
nghĩa, không phải lỗi.

`gross`/`refund`/`net` là `BigDecimal` serialize thành số JSON, số chữ số thập phân không đảm bảo
(`152000000.0` hay `152000000.00`). Client JS xử lý như `number`; VND tối đa vài tỷ nên không mất độ chính xác.

## Cột cần xác nhận (lệch so với AC)

1. `refunds` không có cột `completed_at`. Schema chỉ có `provider_completed_at` (nullable).
   Kế hoạch dùng `provider_completed_at`. Cần xác nhận với owner Refund. Cột này nullable và chưa có
   CHECK gắn với `SUCCESS`: refund `SUCCESS` mà thiếu giá trị sẽ rơi khỏi tổng `refund` và làm `net`
   cao hơn thực tế. Code EH-028 phải set nó trong cùng transaction khi chuyển `SUCCESS`; nên xin Leader
   một migration CHECK.
2. `refunds` không có `created_at` và không có `currency`. Tiền refund quy về tiền tệ qua
   `refunds.order_item_id → order_items.order_id → orders.currency`.
3. `enrollments` không có `created_at`. Dùng `enrolled_at` làm thời điểm tạo.
4. `refunds.status` trong schema có 6 giá trị: `REQUESTED`, `APPROVED`, `REJECTED`, `PROCESSING`, `SUCCESS`,
   `FAILED` (ClassDiagram chỉ có 3 giá trị cuối). Chỉ `SUCCESS` được tính.
5. `revenue.currency` cố định `VND`, nhưng `orders.currency` và `payments.currency` là cột riêng.
   Nếu có đơn ngoại tệ thì phải quyết định cách quy đổi. Hiện giả định mọi đơn là VND.
6. `payments.paid_at` nullable về mặt schema. Dữ liệu `SUCCESS` phải có `paid_at`. Đây là ràng buộc
   nghiệp vụ, chưa có CHECK trong DB.

7. `User.java` hiện rỗng (0 byte), chưa có field `createdAt` cho `counts.users`. Cột `users.created_at`
   có trong V2. EH-024 phụ thuộc entity User của Leader (hoặc dùng native query).

## Kế hoạch truy vấn (thiết kế, chưa triển khai)

Tham số: `:from`, `:to` (Instant). Mọi số dùng `COALESCE(SUM(...), 0)`.

```sql
-- users
SELECT COUNT(*) FROM users
WHERE created_at >= :from AND created_at < :to;

-- courses
SELECT COUNT(*) FROM courses
WHERE created_at >= :from AND created_at < :to;

-- enrollments (tổng và đang active trong kỳ)
SELECT COUNT(*) AS enrollments,
       COUNT(*) FILTER (WHERE status = 'ACTIVE') AS active_enrollments
FROM enrollments
WHERE enrolled_at >= :from AND enrolled_at < :to;

-- orders (mọi status)
SELECT COUNT(*) FROM orders
WHERE created_at >= :from AND created_at < :to;

-- gross (chỉ VND; ngoại tệ chưa hỗ trợ)
SELECT COALESCE(SUM(amount), 0) FROM payments
WHERE status = 'SUCCESS' AND currency = 'VND'
  AND paid_at >= :from AND paid_at < :to;

-- refund (refunds không có currency, lấy qua order)
SELECT COALESCE(SUM(r.amount), 0)
FROM refunds r
JOIN order_items oi ON oi.id = r.order_item_id
JOIN orders o ON o.id = oi.order_id
WHERE r.status = 'SUCCESS' AND o.currency = 'VND'
  AND r.provider_completed_at >= :from AND r.provider_completed_at < :to;

-- net = gross - refund (tính trong service, không cần SQL riêng)
```

Ghi chú về số lượng truy vấn: có thể gom thành một câu nếu cần tối ưu, nhưng EH-024 quyết định.
Chưa cần ở giai đoạn contract.

## Mẫu response

```json
{
  "code": 1000,
  "message": "Success",
  "result": {
    "period": {
      "from": "2026-11-09T00:00:00Z",
      "to": "2026-12-09T00:00:00Z"
    },
    "counts": {
      "users": 128,
      "courses": 14,
      "enrollments": 302,
      "activeEnrollments": 287,
      "orders": 210
    },
    "revenue": {
      "currency": "VND",
      "gross": 152000000.00,
      "refund": 8500000.00,
      "net": 143500000.00
    }
  }
}
```

Số liệu trên là minh họa hình dạng, không phải dữ liệu thật.

## Chưa làm / bàn giao EH-024

- Truy vấn thật (repository/service) cho từng chỉ số.
- Validate kỳ thống kê và trả `400`.
- Thêm `ErrorCode` cho lỗi validation kỳ (file dùng chung, Leader duyệt).
- Guard `ADMIN` ở endpoint (phụ thuộc Auth của Leader).
- Controller `GET /api/v1/admin/dashboard`.

Ngoài phạm vi, cần hỏi trước khi làm (không thuộc contract hiện tại):

- Tỷ lệ tăng trưởng so với kỳ trước (`% kỳ trước`) trên mockup.
- Doanh thu theo chuyên đề (category).
- Top khóa học theo doanh thu.
