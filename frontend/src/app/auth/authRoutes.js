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

export function isAuthPath(pathname) {
  const path = pathname.replace(/\/+$/, "");
  return Object.values(paths).includes(path) || ["/reset-password", "/verify-email"].includes(path);
}

export function readAuthRoute({ pathname, search, hash, state }) {
  const path = pathname.replace(/\/+$/, "");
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
