import {
  readWorkspaceRoute,
  isCourseDetailPath,
  readCourseId,
  isCheckoutPath,
  readCheckoutCourseId,
  isPaymentConfirmationPath,
  readConfirmationCourseId,
} from "../../lib/routes.js";
import { isAuthPath } from "../auth/authRoutes.js";
export function resolveAppRoute(pathname) {
  const path = pathname.replace(/\/+$/, "") || "/";
  const admin = path.match(/^\/admin(?:\/(dashboard|categories|courses|media|taxonomy|users|orders|refunds|notifications|settings))?(?:\/([a-zA-Z0-9-]+))?$/);
  if (admin) {
    const section = admin[1] || "dashboard";
    if (admin[2] && !["courses", "users"].includes(section)) return null;
    return { name: "admin", section, id: admin[2] };
  }
  if (path === "/cart") return { name: "live-checkout" };
  if (path === "/payment/return" || path === "/payment/cancel") return { name: "payment-return" };
  if (path === "/profile") return { name: "profile" };
  if (path === "/") return { name: "home" };
  if (path === "/courses") return { name: "courses" };
  const workspace = readWorkspaceRoute(path);
  if (workspace) return { name: workspace.view, id: workspace.id };
  if (isPaymentConfirmationPath(path))
    return { name: "payment-confirmation", id: readConfirmationCourseId(path) };
  if (isCheckoutPath(path)) return { name: "checkout", id: readCheckoutCourseId(path) };
  if (isCourseDetailPath(path)) return { name: "course-detail", id: readCourseId(path) };
  return null;
}
export function isInternalAppPath(pathname) {
  return resolveAppRoute(pathname) !== null || isAuthPath(pathname);
}
export function getPageTitle(route, { courseTitle, postTitle } = {}) {
  const titles = {
    profile: "Tài khoản của tôi",
    home: "Học công nghệ, xây nền tảng",
    courses: "Khám phá khóa học",
    checkout: "Thanh toán",
    "payment-confirmation": "Xác nhận thanh toán",
    forum: "Diễn đàn tri thức",
    "forum-compose": "Soạn thảo câu hỏi",
    "forum-edit": "Chỉnh sửa câu hỏi",
    "forum-detail": postTitle || "Thảo luận",
    learn: courseTitle || "Phòng học mẫu",
    "course-detail": courseTitle || "Không tìm thấy khóa học",
  };
  if (route.name === "admin") return "Quản trị | E-Hub Tech Academy";
  return `${titles[route.name] || titles.home} | E-Hub Tech Academy`;
}
