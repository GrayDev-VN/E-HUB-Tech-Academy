export function validateLoginField(name, value) {
  if (name === "email") {
    const email = value.trim();
    if (!email) return "Vui lòng nhập email.";
    if (email.length > 254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      return "Email chưa đúng định dạng. Ví dụ: ban@congty.com";
    }
  }
  if (name === "password") {
    if (!value || !value.trim()) return "Vui lòng nhập mật khẩu.";
    if (value.length < 8) return "Mật khẩu cần có ít nhất 8 ký tự.";
  }
  return "";
}
