import { Copy, ReceiptText, ShieldCheck } from "lucide-react";
import { formatCoursePrice } from "@/lib/format.js";
import { formatConfirmationTime } from "../utils/paymentConfirmation.js";

export default function PaymentReceipt({ receipt, onCopy }) {
  return (
    <section className="confirmation-receipt" aria-labelledby="confirmation-receipt-title">
      <div className="confirmation-panel-heading">
        <h2 id="confirmation-receipt-title">
          <ReceiptText size={21} aria-hidden="true" />
          Biên lai điện tử <span>(E-Receipt)</span>
        </h2>
        <span className="confirmation-status-tag">ĐÃ XÁC NHẬN · MẪU</span>
      </div>
      <div className="confirmation-receipt-body">
        <dl className="confirmation-receipt-details">
          <div>
            <dt>Mã đơn hàng</dt>
            <dd className="confirmation-order-code">#{receipt.orderCode}</dd>
          </div>
          <div>
            <dt>Thời gian thanh toán</dt>
            <dd>
              {formatConfirmationTime(receipt.confirmedAt)}
              <small>Thời gian mô phỏng · giờ Việt Nam</small>
            </dd>
          </div>
          <div>
            <dt>Phương thức</dt>
            <dd>{receipt.method}</dd>
          </div>
          <div>
            <dt>Tài khoản học viên</dt>
            <dd>
              {receipt.learnerName}
              <small>{receipt.learnerEmail}</small>
            </dd>
          </div>
          <div>
            <dt>Trạng thái khóa học</dt>
            <dd>
              <span className="confirmation-status-tag">ĐÃ KÍCH HOẠT · ACTIVE MẪU</span>
            </dd>
          </div>
        </dl>
        <div className="confirmation-receipt-total">
          <div>
            <strong>TỔNG THANH TOÁN</strong>
            <small>Số tiền minh họa</small>
          </div>
          <span>{formatCoursePrice(receipt.amount)}</span>
        </div>
        <div className="confirmation-receipt-footer">
          <span>
            <ShieldCheck size={14} aria-hidden="true" />
            Biên lai mẫu, không phải hóa đơn VAT
          </span>
          <button className="home-text-button" type="button" onClick={onCopy}>
            <Copy size={13} aria-hidden="true" />
            Sao chép biên lai
          </button>
        </div>
      </div>
    </section>
  );
}
