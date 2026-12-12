import { useRef, useState } from "react";
import { LoaderCircle, Mail } from "lucide-react";
import AuthField from "./AuthField.jsx";
import { validateLoginField } from "../utils/loginValidation.js";

export default function ForgotPasswordForm({ onSubmit, onFeedback, onPendingChange }) {
  const [email, setEmail] = useState("");
  const [touched, setTouched] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitting = useRef(false);
  const error = validateLoginField("email", email);

  function handleBlur() {
    setTouched(true);
    setEmail((previous) => previous.trim());
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting.current) return;
    setTouched(true);
    if (error) {
      onFeedback({ type: "error", title: "Kiểm tra lại email nhé", message: error });
      event.currentTarget.elements.namedItem("email").focus();
      return;
    }
    submitting.current = true;
    setIsSubmitting(true);
    onPendingChange(true);
    try {
      // ForgotPasswordRequest contains only email; no account lookup in the UI.
      await onSubmit({ email: email.trim() });
    } catch {
      onFeedback({
        type: "error",
        title: "Chưa thể gửi yêu cầu",
        message: "Đã có lỗi xảy ra. Vui lòng thử lại sau.",
      });
    } finally {
      submitting.current = false;
      setIsSubmitting(false);
      onPendingChange(false);
    }
  }

  return (
    <form className="login-form" onSubmit={handleSubmit} noValidate aria-busy={isSubmitting}>
      <AuthField
        label="Email của bạn"
        icon={Mail}
        name="email"
        type="email"
        value={email}
        onChange={(event) => setEmail(event.target.value)}
        onBlur={handleBlur}
        error={touched && error}
        autoComplete="email"
        autoCapitalize="none"
        spellCheck={false}
        placeholder="ban@congty.com"
        readOnly={isSubmitting}
        required
      />
      <p className="auth-form-hint">Sử dụng email bạn đã đăng ký tài khoản E-Hub.</p>
      <button type="submit" className="login-button" disabled={isSubmitting}>
        {isSubmitting ? (
          <>
            <LoaderCircle className="login-spinner" size={18} aria-hidden="true" /> Đang xử lý...
          </>
        ) : (
          "Gửi yêu cầu"
        )}
      </button>
    </form>
  );
}
