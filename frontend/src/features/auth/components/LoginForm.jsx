import { useRef, useState } from "react";
import { KeyRound, LoaderCircle, Mail } from "lucide-react";
import { validateLoginField } from "../utils/loginValidation.js";
import AuthField from "./AuthField.jsx";

export default function LoginForm({ onSubmit, onFeedback, onForgotPassword }) {
  const [values, setValues] = useState({ email: "", password: "" });
  const [touched, setTouched] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitting = useRef(false);
  const errors = {
    email: validateLoginField("email", values.email),
    password: validateLoginField("password", values.password),
  };

  function handleChange(event) {
    const { name, value } = event.target;
    setValues((previous) => ({ ...previous, [name]: value }));
  }

  function handleBlur(event) {
    const { name } = event.target;
    setTouched((previous) => ({ ...previous, [name]: true }));
    if (name === "email") {
      setValues((previous) => ({ ...previous, email: previous.email.trim() }));
    }
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting.current) return;
    setTouched({ email: true, password: true });
    const firstInvalidField = ["email", "password"].find((name) => errors[name]);
    if (firstInvalidField) {
      onFeedback({
        type: "error",
        title: "Kiểm tra lại một chút nhé",
        message: errors[firstInvalidField],
      });
      event.currentTarget.elements.namedItem(firstInvalidField).focus();
      return;
    }
    submitting.current = true;
    setIsSubmitting(true);
    try {
      await onSubmit({ email: values.email.trim(), password: values.password });
    } catch (error) {
      onFeedback({
        type: "error",
        title: "Chưa thể đăng nhập",
        message: error.message || "Đã có lỗi xảy ra. Vui lòng thử lại.",
      });
    } finally {
      submitting.current = false;
      setIsSubmitting(false);
    }
  }

  return (
    <form className="login-form" onSubmit={handleSubmit} noValidate aria-busy={isSubmitting}>
      <AuthField
        label="Email"
        icon={Mail}
        name="email"
        type="email"
        value={values.email}
        onChange={handleChange}
        onBlur={handleBlur}
        error={touched.email && errors.email}
        autoComplete="username"
        autoCapitalize="none"
        spellCheck={false}
        placeholder="ban@congty.com"
        readOnly={isSubmitting}
        required
      />
      <AuthField
        label="Mật khẩu"
        icon={KeyRound}
        name="password"
        type="password"
        value={values.password}
        onChange={handleChange}
        onBlur={handleBlur}
        error={touched.password && errors.password}
        autoComplete="current-password"
        placeholder="Nhập mật khẩu của bạn"
        readOnly={isSubmitting}
        required
        action={
          <button
            type="button"
            className="auth-text-button"
            onClick={onForgotPassword}
            disabled={isSubmitting}
          >
            Quên mật khẩu?
          </button>
        }
      />
      <button type="submit" className="login-button" disabled={isSubmitting}>
        {isSubmitting ? (
          <>
            <LoaderCircle className="login-spinner" size={18} aria-hidden="true" /> Đang đăng
            nhập...
          </>
        ) : (
          "Đăng nhập hệ thống"
        )}
      </button>
    </form>
  );
}
