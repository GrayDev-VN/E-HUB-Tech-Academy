export function validateContent(value, max = 5000) {
  return !value.trim()
    ? "Bạn nhập nội dung trước nhé."
    : value.trim().length > max
      ? `Nội dung tối đa ${max.toLocaleString("vi-VN")} ký tự.`
      : "";
}
