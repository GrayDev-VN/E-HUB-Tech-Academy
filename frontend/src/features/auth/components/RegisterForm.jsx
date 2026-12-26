import { useRef, useState } from "react";
import { KeyRound, LoaderCircle, Mail, UserRound } from "lucide-react";
import AuthField from "./AuthField.jsx";
import { toRegisterRequest, validateRegisterField } from "../utils/registerValidation.js";

const fieldNames = ["displayName", "email", "password", "confirmPassword"];

export default function RegisterForm({ onSubmit, onFeedback, onPendingChange }) {
  const [values, setValues] = useState({
    displayName: "",
    email: "",
    password: "",
    confirmPassword: "",
  });
  const [touched, setTouched] = useState({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitting = useRef(false);
  const errors = Object.fromEntries(
    fieldNames.map((name) => [name, validateRegisterField(name, values[name], values)]),
  );

  function handleChange(event) {
    const { name, value } = event.target;
    setValues((previous) => ({ ...previous, [name]: value }));
  }

  function handleBlur(event) {
    const { name } = event.target;
    setTouched((previous) => ({ ...previous, [name]: true }));
    if (name === "email" || name === "displayName") {
      setValues((previous) => ({ ...previous, [name]: previous[name].trim() }));
    }
  }

  function fieldProps(name) {
    return {
      name,
      value: values[name],
      onChange: handleChange,
      onBlur: handleBlur,
      error: touched[name] && errors[name],
      readOnly: isSubmitting,
      required: true,
    };
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (submitting.current) return;
    setTouched(Object.fromEntries(fieldNames.map((name) => [name, true])));
    const firstInvalidField = fieldNames.find((name) => errors[name]);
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
    onPendingChange(true);
    try {
      await onSubmit(toRegisterRequest(values));
    } catch (error) {
      const feedback = error.status === 409
        ? { title: "Email đã có tài khoản", message: "Hãy đăng nhập bằng email này, hoặc dùng email khác để đăng ký." }
        : error.status === 503
          ? { title: "Chưa gửi được email xác thực", message: "Vui lòng thử lại khi dịch vụ email hoạt động." }
          : { title: "Chưa thể đăng ký", message: error.message || "Đã có lỗi xảy ra. Vui lòng thử lại." };
      onFeedback({
        type: "error",
        ...feedback,
      });
    } finally {
      submitting.current = false;
      setIsSubmitting(false);
      onPendingChange(false);
    }
  }

  return (
    <form
      className="login-form register-form"
      onSubmit={handleSubmit}
      noValidate
      aria-busy={isSubmitting}
    >
      <AuthField
        {...fieldProps("displayName")}
        label="Tên hiển thị"
        icon={UserRound}
        autoComplete="nickname"
        placeholder="Ví dụ: Minh Anh"
      />
      <AuthField
        {...fieldProps("email")}
        label="Email"
        type="email"
        icon={Mail}
        autoComplete="email"
        autoCapitalize="none"
        spellCheck={false}
        placeholder="ban@congty.com"
      />
      <AuthField
        {...fieldProps("password")}
        label="Mật khẩu"
        type="password"
        icon={KeyRound}
        autoComplete="new-password"
        placeholder="Tối thiểu 8 ký tự"
        minLength={8}
      />
      <AuthField
        {...fieldProps("confirmPassword")}
        label="Xác nhận mật khẩu"
        type="password"
        icon={KeyRound}
        autoComplete="new-password"
        placeholder="Nhập lại mật khẩu"
      />
      <button type="submit" className="login-button" disabled={isSubmitting}>
        {isSubmitting ? (
          <>
            <LoaderCircle className="login-spinner" size={18} aria-hidden="true" /> Đang tạo tài
            khoản...
          </>
        ) : (
          "Tạo tài khoản"
        )}
      </button>
    </form>
  );
}
