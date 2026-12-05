export function learningUrl(courseId, videoId) {
  return `/learn/${encodeURIComponent(courseId)}${videoId ? `?video=${encodeURIComponent(videoId)}` : ""}`;
}

export function forumPostUrl(id) {
  return `/forum/posts/${encodeURIComponent(id)}`;
}

export function readWorkspaceRoute(pathname) {
  const path = pathname.replace(/\/+$/, "") || "/";
  if (path === "/forum") return { view: "forum" };
  if (path === "/forum/new") return { view: "forum-compose" };
  const match = path.match(/^\/(learn|forum\/posts)\/([^/]+)(\/edit)?$/);
  if (!match || (match[1] === "learn" && match[3])) return null;
  try {
    const id = decodeURIComponent(match[2]);
    if (!id || id.includes("/") || id.includes("\\")) return null;
    return { view: match[1] === "learn" ? "learn" : match[3] ? "forum-edit" : "forum-detail", id };
  } catch {
    return null;
  }
}

export function courseDetailUrl(id) {
  return `/courses/${encodeURIComponent(id)}`;
}

export function isCourseDetailPath(pathname) {
  return /^\/courses\/[^/]+\/?$/.test(pathname);
}

export function readCourseId(pathname) {
  if (!isCourseDetailPath(pathname)) return null;
  try {
    const id = decodeURIComponent(pathname.replace(/\/$/, "").slice("/courses/".length));
    return id && !id.includes("/") && !id.includes("\\") ? id : null;
  } catch {
    return null;
  }
}

export function checkoutUrl(courseId) {
  return `/checkout/${encodeURIComponent(courseId)}`;
}

export function isCheckoutPath(pathname) {
  return /^\/checkout\/[^/]+\/?$/.test(pathname);
}

export function readCheckoutCourseId(pathname) {
  if (!isCheckoutPath(pathname)) return null;
  try {
    const id = decodeURIComponent(pathname.replace(/\/$/, "").slice("/checkout/".length));
    return id && !id.includes("/") && !id.includes("\\") ? id : null;
  } catch {
    return null;
  }
}

export function paymentConfirmationUrl(courseId) {
  return `/checkout/${encodeURIComponent(courseId)}/confirmation`;
}

export function isPaymentConfirmationPath(pathname) {
  return /^\/checkout\/[^/]+\/confirmation\/?$/.test(pathname);
}

export function readConfirmationCourseId(pathname) {
  if (!isPaymentConfirmationPath(pathname)) return null;
  const checkoutPath = pathname.replace(/\/confirmation\/?$/, "");
  return isCheckoutPath(checkoutPath) ? readCheckoutCourseId(checkoutPath) : null;
}
