import { validateLoginField } from "./loginValidation.js";

export function validateResetPasswordField(name, value, values) {
  if (name === "newPassword") return validateLoginField("password", value);
  if (name === "confirmPassword") {
    if (!value) return "Vui lòng xác nhận mật khẩu mới.";
    return value === values.newPassword ? "" : "Mật khẩu xác nhận chưa khớp.";
  }
  return "";
}

export function toResetPasswordRequest(token, values) {
  if (!token || !token.trim()) throw new Error("Reset token is required");
  return { token, newPassword: values.newPassword };
}

export function readAuthLocation({ pathname, search }) {
  if (pathname.replace(/\/+$/, "") === "/reset-password") {
    return { view: "reset-password", token: new URLSearchParams(search).get("token") ?? "" };
  }
  return { view: "login", token: "" };
}
