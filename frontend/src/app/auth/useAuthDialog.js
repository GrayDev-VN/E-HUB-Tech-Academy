import { useCallback } from "react";
import { resolveAppRoute } from "../router/routes.js";
import { authPathFor, readAuthRoute } from "./authRoutes.js";

function backgroundFor(candidate) {
  if (typeof candidate === "string" && candidate.startsWith("/") && !candidate.startsWith("//")) {
    const url = new URL(candidate, window.location.origin);
    if (url.origin === window.location.origin && resolveAppRoute(url.pathname)) return url;
  }
  return new URL("/", window.location.origin);
}

export default function useAuthDialog({ location, navigate }) {
  const auth = readAuthRoute(location);
  const currentUrl = location.pathname + location.search + location.hash;
  const background = auth.view === "home" ? location : backgroundFor(location.state?.authReturn);
  const returnTo = auth.view === "home" ? currentUrl : background.pathname + background.search + background.hash;

  const show = useCallback((view) => {
    const path = authPathFor(view);
    if (!path) return;
    navigate(path, {
      replace: path === location.pathname || Boolean(auth.verificationToken) || auth.view === "reset-password",
      scroll: false,
      state: { authReturn: returnTo, authStep: view },
    });
  }, [auth.verificationToken, auth.view, location.pathname, navigate, returnTo]);

  const close = useCallback(() => {
    navigate(returnTo, { replace: true, scroll: false });
  }, [navigate, returnTo]);

  const completeVerification = useCallback((verification) => {
    navigate("/login", { replace: true, scroll: false, state: { authReturn: returnTo, verification } });
  }, [navigate, returnTo]);

  return { ...auth, background, show, close, completeVerification };
}
