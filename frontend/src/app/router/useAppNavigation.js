import { useCallback, useEffect, useState } from "react";
import { isInternalAppPath } from "./routes.js";
const readLocation = () => ({
  pathname: window.location.pathname,
  search: window.location.search,
  hash: window.location.hash,
  state: window.history.state,
});
export default function useAppNavigation() {
  const [location, setLocation] = useState(readLocation);
  const commit = useCallback((url, { replace = false, scroll = true, state = null } = {}) => {
    window.history[replace ? "replaceState" : "pushState"](state, "", url);
    setLocation(readLocation());
    if (scroll) window.scrollTo({ top: 0, behavior: "instant" });
  }, []);
  const navigate = useCallback((url, options) => commit(url, options), [commit]);
  const replace = useCallback((url) => commit(url, { replace: true, scroll: false }), [commit]);
  useEffect(() => {
    const handlePopState = () => setLocation(readLocation());
    window.addEventListener("popstate", handlePopState);
    return () => window.removeEventListener("popstate", handlePopState);
  }, []);
  const handleLinkClick = useCallback(
    (event) => {
      if (
        event.defaultPrevented ||
        event.button !== 0 ||
        event.metaKey ||
        event.ctrlKey ||
        event.shiftKey ||
        event.altKey
      )
        return;
      const link = event.target.closest("a[href]");
      if (
        !link ||
        link.target ||
        link.hasAttribute("download") ||
        link.getAttribute("href").startsWith("#")
      )
        return;
      const url = new URL(link.href);
      if (url.origin !== window.location.origin || !isInternalAppPath(url.pathname)) return;
      event.preventDefault();
      navigate(url.pathname + url.search + url.hash);
      if (url.hash)
        requestAnimationFrame(() => document.getElementById(url.hash.slice(1))?.scrollIntoView());
    },
    [navigate],
  );
  return { location, navigate, replace, handleLinkClick };
}
