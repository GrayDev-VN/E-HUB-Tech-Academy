import { useState } from "react";
import { Check, Copy, Landmark } from "lucide-react";
import { formatCoursePrice } from "@/lib/format.js";

// Presentation values only; replace with verified payment-session data when connected.
const transferDemo = {
  bank: "MB Bank (Quân Đội)",
  account: "DEMO 0000 0000",
  owner: "E-HUB ACADEMY · MINH HỌA",
  reference: "EHUB DEMO",
};

export default function BankTransferDetails({ amount }) {
  const [feedback, setFeedback] = useState(null);
  async function copy(value, field) {
    try {
      await navigator.clipboard.writeText(value);
      setFeedback({ field, error: false, message: "Đã sao chép dữ liệu mẫu." });
    } catch {
      setFeedback({
        field,
        error: true,
        message: "Chưa sao chép được. Bạn có thể chọn nội dung để sao chép thủ công.",
      });
    }
  }
  function copyButton(value, field, label) {
    const copied = feedback?.field === field && !feedback.error;
    return (
      <button
        className="payment-copy-button"
        type="button"
        onClick={() => copy(value, field)}
        aria-label={`Sao chép ${label} minh họa`}
        title={`Sao chép ${label} minh họa`}
      >
        {copied ? <Check size={15} aria-hidden="true" /> : <Copy size={15} aria-hidden="true" />}
        {field === "reference" && <span>{copied ? "Đã chép" : "Sao chép"}</span>}
      </button>
    );
  }
  return (
    <div className="payment-bank-details" aria-labelledby="payment-bank-title">
      <div className="payment-bank-heading">
        <span id="payment-bank-title">
          <Landmark size={15} aria-hidden="true" />
          Thông tin chuyển khoản
        </span>
        <small>Minh họa</small>
      </div>
      <dl className="payment-bank-fields">
        <div>
          <dt>Ngân hàng thụ hưởng</dt>
          <dd>{transferDemo.bank}</dd>
        </div>
        <div>
          <dt>Số tài khoản</dt>
          <dd>
            <span className="payment-account-number">{transferDemo.account}</span>
            {copyButton(transferDemo.account, "account", "số tài khoản")}
          </dd>
        </div>
        <div>
          <dt>Chủ tài khoản</dt>
          <dd className="payment-account-owner">{transferDemo.owner}</dd>
        </div>
        <div className="payment-bank-amount">
          <dt>Số tiền thanh toán</dt>
          <dd>
            <strong>{formatCoursePrice(amount)}</strong>
            {copyButton(String(amount), "amount", "số tiền")}
          </dd>
        </div>
      </dl>
      <div className="payment-transfer-reference">
        <label htmlFor="payment-transfer-content">Nội dung chuyển khoản (bắt buộc)</label>
        <div>
          <input
            id="payment-transfer-content"
            value={transferDemo.reference}
            readOnly
            aria-label="Nội dung chuyển khoản minh họa"
          />
          {copyButton(transferDemo.reference, "reference", "nội dung chuyển khoản")}
        </div>
      </div>
      <p className="payment-bank-demo-note">Dữ liệu minh họa, không dùng để chuyển khoản.</p>
      {feedback && (
        <p className={`payment-copy-feedback${feedback.error ? " is-error" : ""}`} role="status">
          {feedback.message}
        </p>
      )}
    </div>
  );
}
