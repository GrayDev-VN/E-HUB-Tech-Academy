import {
  readWorkspaceRoute,
  isCourseDetailPath,
  readCourseId,
  isCheckoutPath,
  readCheckoutCourseId,
  isPaymentConfirmationPath,
  readConfirmationCourseId,
} from "../../lib/routes.js";
export function resolveAppRoute(pathname) {
  const path = pathname.replace(/\/+$/, "") || "/";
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
  return resolveAppRoute(pathname) !== null;
}
export function getPageTitle(route, { courseTitle, postTitle } = {}) {
  const titles = {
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
  return `${titles[route.name] || titles.home} | E-Hub Tech Academy`;
}
