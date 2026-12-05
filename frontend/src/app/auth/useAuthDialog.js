import { useCallback, useEffect, useState } from "react";
import { readAuthLocation } from "../../features/auth/utils/resetPasswordValidation.js";
function readAuth() {
  const initial = readAuthLocation(window.location);
  return initial.view === "reset-password" ? initial : { view: "home", token: "" };
}
export default function useAuthDialog(replace) {
  const [auth, setAuth] = useState(readAuth);
  useEffect(() => {
    const syncAuth = () => setAuth(readAuth());
    window.addEventListener("popstate", syncAuth);
    return () => window.removeEventListener("popstate", syncAuth);
  }, []);
  const show = useCallback(
    (view) => {
      if (window.location.pathname.replace(/\/+$/, "") === "/reset-password") replace("/");
      setAuth({ view, token: "" });
    },
    [replace],
  );
  const close = useCallback(() => show("home"), [show]);
  return { ...auth, show, close };
}
