import { useState } from "react";
import { ArrowLeft, CircleCheck, Link2Off } from "lucide-react";
import AuthLayout from "../components/AuthLayout.jsx";
import ResetPasswordForm from "../components/ResetPasswordForm.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import { toResetPasswordRequest } from "../utils/resetPasswordValidation.js";

export default function ResetPasswordPage({
  token = "",
  isPreview = false,
  onLogin,
  onRequestNewLink,
  onResetPassword,
}) {
  const { notification, notify, dismiss } = useFeedback();
  const [submitted, setSubmitted] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const missingToken = !isPreview && !token.trim();
  const isDemo = isPreview || !onResetPassword;

  async function handleReset(values) {
    dismiss();
    if (!isDemo) await onResetPassword(toResetPasswordRequest(token, values));
    // Preview is a separate outcome, never a real password-change success.
    setSubmitted(true);
  }

  let title = "Đặt mật khẩu mới";
  let description = "Nhập mật khẩu mới và xác nhận lại để tiếp tục.";
  if (missingToken) {
    title = "Liên kết chưa hợp lệ";
    description =
      "Liên kết này thiếu mã xác nhận. Hãy mở đầy đủ liên kết trong email hoặc yêu cầu một liên kết mới.";
  } else if (submitted) {
    title = isDemo ? "Hoàn tất bản xem trước" : "Đã đổi mật khẩu";
    description = isDemo
      ? "Bạn đã đi hết luồng giao diện đặt mật khẩu mới."
      : "Bạn có thể đăng nhập bằng mật khẩu mới của mình.";
  }

  return (
    <AuthLayout
      variant="reset-password"
      title={title}
      description={description}
      notification={notification}
      onDismiss={dismiss}
    >
      {missingToken ? (
        <div className="recovery-result">
          <div className="recovery-result-icon recovery-result-icon--warning">
            <Link2Off size={30} aria-hidden="true" />
          </div>
          <button
            className="login-button recovery-primary"
            type="button"
            onClick={onRequestNewLink}
          >
            Yêu cầu liên kết mới
          </button>
        </div>
      ) : submitted ? (
        <div className="recovery-result" key="completed">
          <div className="recovery-result-icon">
            <CircleCheck size={30} aria-hidden="true" />
          </div>
          {isDemo && (
            <p className="auth-demo-note" role="status">
              Chưa gọi API: mật khẩu tài khoản chưa được thay đổi.
            </p>
          )}
          <button className="login-button recovery-primary" type="button" onClick={onLogin}>
            Về đăng nhập
          </button>
        </div>
      ) : (
        <>
          <ResetPasswordForm
            onSubmit={handleReset}
            onFeedback={notify}
            onPendingChange={setIsSubmitting}
          />
          {isDemo && (
            <p className="auth-demo-note">Bản xem trước giao diện: chưa đổi mật khẩu thật.</p>
          )}
          <p className="register-link">
            <button
              className="auth-text-button"
              type="button"
              onClick={onRequestNewLink}
              disabled={isSubmitting}
            >
              Yêu cầu liên kết mới
            </button>
          </p>
        </>
      )}
      {!submitted && (
        <p className="register-link">
          <button
            className="auth-text-button auth-back-button"
            type="button"
            onClick={onLogin}
            disabled={isSubmitting}
          >
            <ArrowLeft size={15} aria-hidden="true" /> Về đăng nhập
          </button>
        </p>
      )}
    </AuthLayout>
  );
}
