# E-HUB trên một EC2

Chạy từ thư mục gốc của bản phát hành trên Linux. Stack EC2 dùng volume riêng, độc lập với Compose local. Chuẩn bị Docker Compose, hai bản ghi DNS cho web và media, một chứng chỉ TLS hợp lệ cho cả hai tên miền. Chỉ cho phép truy cập web qua 80/443, giới hạn SSH theo nguồn quản trị. Với staging, giới hạn thêm người có thể truy cập cho đến khi cần nhận webhook. [Hướng dẫn AWS](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/security-group-rules-reference.html).

## 1. Cấu hình ngoài Git

Tạo /etc/ehub/production.env từ .env.example với quyền đọc riêng cho người vận hành. Thay toàn bộ thông tin thử, tạo mật khẩu riêng cho PostgreSQL, MinIO, Admin và khóa JWT mới. Điền SMTP và địa chỉ gửi đã xác thực. Thêm các dòng sau, thay hai tên miền ví dụ.

```dotenv
EHUB_RUNTIME_ENV=/etc/ehub/production.env
EHUB_TLS_DIR=/etc/ehub/tls
WEB_HOST=learn.example.com
MEDIA_HOST=media.example.com
PAYOS_ENABLED=false
PAYOS_CHECKOUT_ENABLED=false
```

Đặt fullchain.pem và privkey.pem trong thư mục TLS, đảm bảo file hoặc đích symlink nằm trong thư mục mount. Compose lấy địa chỉ web, URL chuyển hướng thanh toán và địa chỉ ký media từ hai tên miền. Hãy dùng cùng vùng MinIO us-east-1 như cấu hình mặc định. Chỉ API nội bộ được phép ghi dữ liệu media. Nginx ở host media chuyển GET/HEAD và OPTIONS đến cổng S3, giữ nguyên Host. Không mở console MinIO, PostgreSQL hoặc cổng backend ra Internet.

## 2. Khởi tạo hoặc nâng cấp

```bash
set -euo pipefail
dc() {
  docker compose -p ehub-ec2 --env-file /etc/ehub/production.env -f docker-compose.ec2.yaml "$@"
}
dc config --quiet
dc build web backend
dc up -d --wait postgres minio
dc run --rm --no-deps minio-init
db() {
  dc exec -T postgres sh -c 'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
}
db <<< "SELECT to_regclass('public.users'),to_regclass('public.payment_exceptions');"
```

**Chỉ với database mới và trống**, chạy tất cả file SQL theo thứ tự số. Nếu khôi phục dữ liệu đã có, bỏ qua đoạn này.

```bash
while IFS= read -r file; do
  echo "$file"
  db < "$file"
done < <(printf '%s\n' backend/src/main/resources/db/manual/V*.sql | sort -V)
```

**Nếu nâng cấp từ V21**, sao lưu PostgreSQL và bucket, kiểm tra khả năng phục hồi và tạm ngừng nhận đơn trong lúc nâng cấp. Chạy duy nhất V22 nếu chưa áp dụng. Giữ nguyên object key khi sao chép media. Không đồng bộ tài khoản thử hoặc bài giảng demo vào bản bán thật.

```bash
db < backend/src/main/resources/db/manual/V22__payment_reconciliation.sql
```

## 3. Kiểm tra trước khi công khai

```bash
dc up -d
dc ps -a
dc exec -T web nginx -t
curl -fsS https://learn.example.com/api/v1/health
curl -fsS 'https://learn.example.com/api/v1/courses?page=0&size=1'
```

Thay domain trong lệnh curl. Thử đăng ký, xác thực email, đăng nhập lại, tải trang trực tiếp /profile, quyền khách và học viên, ghi danh miễn phí, phát và tua video, tải PDF, đổi avatar và tạo khóa từ Admin. Kiểm tra URL media không ký bị từ chối. Thử mở lại /payment/return và /payment/cancel từ thanh địa chỉ.

Sau khi qua các bước trên, làm theo [hướng dẫn payOS](PAYOS_SETUP.md). Khi đổi biến môi trường, chạy `dc up -d --force-recreate backend`. Kiểm tra lại thanh toán, quyền học, đối soát và hoàn tiền trên môi trường kiểm soát trước khi mở bán.

Khi có sự cố, khóa tạo link mới, giữ nhận thông báo của giao dịch đã tạo, lưu lại log và đối soát. Quay lại phiên bản ứng dụng tương thích với schema đã nâng cấp. Không xóa volume. Chỉ khôi phục dữ liệu từ bản sao đã kiểm tra và có kế hoạch bảo toàn các giao dịch mới.
