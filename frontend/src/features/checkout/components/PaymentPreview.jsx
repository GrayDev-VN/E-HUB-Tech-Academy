import {
  ArrowLeft,
  CircleAlert,
  CircleCheck,
  Clock3,
  Info,
  LoaderCircle,
  QrCode,
  RotateCcw,
  ShieldCheck,
} from "lucide-react";
import BankTransferDetails from "./BankTransferDetails.jsx";
import { courseDetailUrl } from "@/lib/routes.js";
import { formatCountdown } from "../utils/checkoutPreview.js";

const states = {
  SUCCESS: {
    icon: CircleCheck,
    title: "Giao diện thanh toán thành công",
    description:
      "Đây là trạng thái thành công minh họa. Chưa có giao dịch hoặc quyền học thật được tạo.",
    label: "Thành công · mô phỏng",
  },
  FAILED: {
    icon: CircleAlert,
    title: "Thanh toán chưa hoàn tất",
    description:
      "Khi thanh toán không thành công, bạn có thể thử lại. Mô phỏng này không trừ tiền từ tài khoản.",
    label: "Thất bại · mô phỏng",
  },
  EXPIRED: {
    icon: Clock3,
    title: "Phiên thanh toán đã hết hạn",
    description:
      "Tạo phiên mới trước khi tiếp tục. Không sử dụng lại thông tin của phiên đã hết hạn.",
    label: "Hết hạn · mô phỏng",
  },
};
export default function PaymentPreview({ course, status, seconds, onRetry, onCheck }) {
  const state = states[status];
  if (state) {
    const Icon = state.icon;
    return (
      <section
        className={`payment-preview payment-result payment-result--${status.toLowerCase()}`}
        aria-labelledby="payment-result-title"
        role="status"
      >
        <span className="payment-result-icon">
          <Icon size={39} strokeWidth={1.5} aria-hidden="true" />
        </span>
        <span className="payment-status-pill">{state.label}</span>
        <h2 id="payment-result-title">{state.title}</h2>
        <p>{state.description}</p>
        {status === "SUCCESS" ? (
          <a className="home-button home-button-primary" href={courseDetailUrl(course.id)}>
            <ArrowLeft size={16} aria-hidden="true" />
            Về chi tiết khóa học
          </a>
        ) : (
          <button className="home-button home-button-primary" type="button" onClick={onRetry}>
            <RotateCcw size={16} aria-hidden="true" />
            Tạo lại phiên mẫu
          </button>
        )}
        <span className="payment-result-footnote">
          Bạn đang xem trước giao diện, không phải kết quả từ ngân hàng.
        </span>
      </section>
    );
  }
  return (
    <section className="payment-preview" aria-labelledby="payment-preview-title">
      <div className="payment-method-heading">
        <span className="payment-method-icon">
          <QrCode size={22} aria-hidden="true" />
        </span>
        <div>
          <h2 id="payment-preview-title">Quét mã hoặc mở cổng thanh toán</h2>
          <p>Thông tin thanh toán sẽ xuất hiện sau khi bạn đăng nhập và tạo đơn.</p>
        </div>
        <span className="payment-provider-badge">Xem trước</span>
      </div>
      <div className="payment-preview-body">
        <div className="payment-qr-placeholder" aria-label="Vị trí mã QR, chưa có mã thanh toán">
          <div className="payment-qr-frame" aria-hidden="true">
            <QrCode size={112} strokeWidth={1.2} />
            <span className="payment-scan-line" />
          </div>
          <strong>Mã QR sẽ hiển thị tại đây</strong>
          <span>Chưa có mã thanh toán</span>
        </div>
        <BankTransferDetails amount={course.price} />
      </div>
      <div className="payment-waiting">
        <span className="payment-waiting-icon">
          <LoaderCircle size={18} aria-hidden="true" />
        </span>
        <div>
          <strong>Chờ thanh toán · trạng thái mẫu</strong>
          <p>
            Phiên mẫu còn <span className="payment-countdown">{formatCountdown(seconds)}</span>.
            Chưa có giao dịch đang được theo dõi.
          </p>
        </div>
        <button type="button" className="home-text-button" onClick={onCheck}>
          Kiểm tra trạng thái
        </button>
      </div>
      <p className="payment-verification-note">
        <ShieldCheck size={15} aria-hidden="true" />
        Nút kiểm tra trạng thái không tự xác nhận thanh toán thành công.
      </p>
      <div className="payment-preview-info">
        <Info size={16} aria-hidden="true" />
        <p>
          Bản xem trước không có mã QR hoặc thông tin nhận tiền thật. Bạn có thể thử các trạng thái
          ở phần mô phỏng bên dưới.
        </p>
      </div>
    </section>
  );
}
