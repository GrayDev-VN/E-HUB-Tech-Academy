import { formatCoursePrice } from "../../../lib/format.js";

export function createConfirmationPreview(course, confirmedAt) {
  return {
    orderCode: `EHUB-DEMO-${course.id.replace(/^demo-/, "").toUpperCase()}`,
    confirmedAt,
    method: "Chuyển khoản ngân hàng · minh họa",
    learnerName: "Học viên E-Hub (mẫu)",
    learnerEmail: "learner@example.com",
    amount: course.price,
  };
}

export function formatConfirmationTime(isoDate) {
  return new Intl.DateTimeFormat("vi-VN", {
    dateStyle: "short",
    timeStyle: "short",
    timeZone: "Asia/Ho_Chi_Minh",
  }).format(new Date(isoDate));
}

export function confirmationReceiptText(receipt, courseTitle) {
  return [
    "E-HUB TECH ACADEMY - BIÊN LAI MINH HỌA",
    "Không phải chứng từ thanh toán hoặc hóa đơn VAT.",
    "",
    `Mã đơn hàng mẫu: ${receipt.orderCode}`,
    `Thời gian mô phỏng (giờ Việt Nam): ${formatConfirmationTime(receipt.confirmedAt)}`,
    `Khóa học: ${courseTitle}`,
    `Học viên mẫu: ${receipt.learnerName}`,
    `Email mẫu: ${receipt.learnerEmail}`,
    `Phương thức mẫu: ${receipt.method}`,
    "Trạng thái mô phỏng: Thanh toán thành công / Khóa học ACTIVE",
    `Tổng thanh toán mẫu: ${formatCoursePrice(receipt.amount)}`,
    "",
    "Bản xem trước không tạo giao dịch hay cấp quyền học thật.",
  ].join("\n");
}
