import { createAdminFixtures } from "../mocks/admin.js";

// Preview only: no HTTP calls, files or identities are persisted.
export const createAdminPreview = () => createAdminFixtures();
export const adminId = () => `preview-${crypto.randomUUID()}`;
export const formatAdminMoney = (value) =>
  new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency: "VND",
    maximumFractionDigits: 0,
  }).format(value);
export function changeUserStatus(users, id) {
  const selected = users.find((user) => user.id === id);
  if (!selected) throw new Error("Không tìm thấy người dùng.");
  if (
    selected.role === "ADMIN" &&
    selected.status === "ACTIVE" &&
    users.filter((user) => user.role === "ADMIN" && user.status === "ACTIVE").length <= 1
  ) {
    throw new Error("Không thể khóa quản trị viên hoạt động cuối cùng (409).");
  }
  return users.map((user) =>
    user.id === id ? { ...user, status: user.status === "ACTIVE" ? "BLOCKED" : "ACTIVE" } : user,
  );
}
export function validateAdminFile(file, kind) {
  const allowed = {
    video: { "video/mp4": ["mp4"], "video/webm": ["webm"] },
    thumbnail: { "image/jpeg": ["jpg", "jpeg"], "image/png": ["png"], "image/webp": ["webp"] },
    attachment: { "application/pdf": ["pdf"] },
  };
  if (!file || !file.size) throw new Error("Vui lòng chọn file có nội dung.");
  if (!allowed[kind]?.[file.type]?.includes(file.name.split(".").pop().toLowerCase()))
    throw new Error("Định dạng file không hợp lệ.");
  if (kind === "thumbnail" && file.size > 7 * 1024 * 1024)
    throw new Error("Ảnh bìa tối đa 7 MB.");
  if (file.size > 512 * 1024 * 1024) throw new Error("Cấu hình backend hiện giới hạn 512 MB/file.");
  return file.name;
}
export function previewRevenue(orders, refunds) {
  const gross = orders
    .filter((order) => order.paymentStatus === "SUCCESS")
    .reduce((sum, order) => sum + order.total, 0);
  const refund = refunds
    .filter((item) => item.status === "SUCCESS")
    .reduce((sum, item) => sum + item.amount, 0);
  return { gross, refund, net: gross - refund };
}
