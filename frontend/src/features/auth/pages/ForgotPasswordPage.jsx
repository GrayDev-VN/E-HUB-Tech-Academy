import { useState } from "react";
import { ArrowLeft, MailCheck } from "lucide-react";
import AuthLayout from "../components/AuthLayout.jsx";
import ForgotPasswordForm from "../components/ForgotPasswordForm.jsx";
import useFeedback from "@/hooks/useFeedback.js";

export default function ForgotPasswordPage({ onLogin, onRequestReset, onPreviewReset }) {
  const { notification, notify, dismiss } = useFeedback();
  const [submitted, setSubmitted] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isDemo = !onRequestReset;

  async function handleRequest(request) {
    dismiss();
    if (onRequestReset) await onRequestReset(request);
    setSubmitted(true);
  }

  function handleTryAgain() {
    dismiss();
    setSubmitted(false);
  }

  return (
    <AuthLayout
      variant="forgot-password"
      title={submitted ? "Kiểm tra hộp thư nhé" : "Quên mật khẩu?"}
      description={
        submitted
          ? "Nếu email này được đăng ký, hướng dẫn đặt lại mật khẩu sẽ được gửi đến hộp thư của bạn."
          : "Nhập email đã đăng ký để nhận hướng dẫn đặt lại mật khẩu."
      }
      notification={notification}
      onDismiss={dismiss}
    >
      {submitted ? (
        <div className="recovery-result">
          <div className="recovery-result-icon">
            <MailCheck size={30} aria-hidden="true" />
          </div>
          {isDemo && (
            <p className="auth-demo-note" role="status">
              Bản xem trước giao diện: chưa gửi email thật.
            </p>
          )}
          <div className="recovery-tips">
            <p>Chưa thấy email?</p>
            <ul>
              <li>Kiểm tra mục Spam hoặc thư rác.</li>
              <li>Kiểm tra lại địa chỉ email đã nhập.</li>
            </ul>
          </div>
          <button
            className="auth-text-button recovery-retry"
            type="button"
            onClick={handleTryAgain}
          >
            Thử email khác
          </button>
          {isDemo && onPreviewReset && (
            <button
              className="auth-text-button recovery-preview"
              type="button"
              onClick={onPreviewReset}
            >
              Xem thử màn đặt mật khẩu mới
            </button>
          )}
        </div>
      ) : (
        <>
          <ForgotPasswordForm
            onSubmit={handleRequest}
            onFeedback={notify}
            onPendingChange={setIsSubmitting}
          />
          {isDemo && (
            <p className="auth-demo-note">
              Bản xem trước giao diện: chưa kết nối dịch vụ gửi email.
            </p>
          )}
        </>
      )}
      <p className="register-link">
        <button
          type="button"
          className="auth-text-button auth-back-button"
          onClick={onLogin}
          disabled={isSubmitting}
        >
          <ArrowLeft size={15} aria-hidden="true" /> Về đăng nhập
        </button>
      </p>
    </AuthLayout>
  );
}
