import { readAuthLocation } from "../../features/auth/utils/resetPasswordValidation.js";

const paths = {
  login: "/login",
  register: "/register",
  "check-email": "/register",
  "forgot-password": "/forgot-password",
};

export function authPathFor(view) {
  return paths[view];
}

function trimTrailingSlashes(pathname) {
  let end = pathname.length;
  while (end > 0 && pathname[end - 1] === "/") end--;
  return pathname.slice(0, end);
}

export function isAuthPath(pathname) {
  const path = trimTrailingSlashes(pathname);
  return Object.values(paths).includes(path) || ["/reset-password", "/verify-email"].includes(path);
}

export function readAuthRoute({ pathname, search, hash, state }) {
  const path = trimTrailingSlashes(pathname);
  if (path === "/verify-email") {
    return { view: "login", verificationToken: hash?.slice(1) ?? "" };
  }
  if (path === "/login") {
    return {
      view: "login",
      verificationToken: new URLSearchParams(hash?.slice(1)).get("verify") ?? "",
      verification: state?.verification,
    };
  }
  if (path === "/register") return { view: state?.authStep === "check-email" ? "check-email" : "register" };
  if (path === "/forgot-password") return { view: "forgot-password" };
  if (path === "/reset-password") return readAuthLocation({ pathname, search, hash });
  return { view: "home" };
}
