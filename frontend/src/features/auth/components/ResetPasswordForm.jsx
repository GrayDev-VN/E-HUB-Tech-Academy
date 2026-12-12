import { useRef, useState } from "react";
import { KeyRound, LoaderCircle } from "lucide-react";
import AuthField from "./AuthField.jsx";
import { validateResetPasswordField } from "../utils/resetPasswordValidation.js";

const fieldNames = ["newPassword", "confirmPassword"];

export default function ResetPasswordForm({ onSubmit, onFeedback, onPendingChange }) {
  const [values, setValues] = useState({ newPassword: "", confirmPassword: "" });
  const [touched, setTouched] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitting = useRef(false);
  const errors = Object.fromEntries(
    fieldNames.map((name) => [name, validateResetPasswordField(name, values[name], values)]),
  );

  function handleChange(event) {
    const { name, value } = event.target;
    setValues((previous) => ({ ...previous, [name]: value }));
  }

  function handleBlur(event) {
    const { name } = event.target;
    setTouched((previous) => ({ ...previous, [name]: true }));
  }

  function fieldProps(name) {
    return {
      name,
      value: values[name],
      onChange: handleChange,
      onBlur: handleBlur,
      error: touched[name] && errors[name],
      readOnly: isSubmitting,
      type: "password",
      autoComplete: "new-password",
      required: true,
    };
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting.current) return;
    setTouched({ newPassword: true, confirmPassword: true });
    const firstInvalidField = fieldNames.find((name) => errors[name]);
    if (firstInvalidField) {
      onFeedback({
        type: "error",
        title: "Kiểm tra lại mật khẩu nhé",
        message: errors[firstInvalidField],
      });
      event.currentTarget.elements.namedItem(firstInvalidField).focus();
      return;
    }
    submitting.current = true;
    setIsSubmitting(true);
    onPendingChange(true);
    try {
      await onSubmit(values);
    } catch {
      onFeedback({
        type: "error",
        title: "Chưa thể đổi mật khẩu",
        message:
          "Vui lòng thử lại. Nếu liên kết đã hết hạn hoặc được sử dụng, hãy yêu cầu một liên kết mới.",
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
        {...fieldProps("newPassword")}
        label="Mật khẩu mới"
        icon={KeyRound}
        placeholder="Tối thiểu 8 ký tự"
        minLength={8}
      />
      <AuthField
        {...fieldProps("confirmPassword")}
        label="Xác nhận mật khẩu mới"
        icon={KeyRound}
        placeholder="Nhập lại mật khẩu mới"
      />
      <button type="submit" className="login-button" disabled={isSubmitting}>
        {isSubmitting ? (
          <>
            <LoaderCircle className="login-spinner" size={18} aria-hidden="true" /> Đang xử lý...
          </>
        ) : (
          "Đổi mật khẩu"
        )}
      </button>
    </form>
  );
}
