import { validateLoginField } from "./loginValidation.js";

export function validateRegisterField(name, value, values) {
  if (name === "displayName") {
    return value.trim() ? "" : "Vui lòng nhập tên hiển thị.";
  }
  if (name === "confirmPassword") {
    if (!value) return "Vui lòng nhập lại mật khẩu.";
    return value === values.password ? "" : "Mật khẩu xác nhận chưa khớp.";
  }
  return validateLoginField(name, value);
}

// Confirmation is a UI check; the API receives only RegisterRequest fields.
export function toRegisterRequest(values) {
  return {
    email: values.email.trim(),
    password: values.password,
    displayName: values.displayName.trim(),
  };
}
