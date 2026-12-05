import { useLayoutEffect, useRef } from "react";

// Replay Home entrances when content re-enters the viewport, including filtered cards.
export default function useScrollReveal() {
  const rootRef = useRef(null);

  useLayoutEffect(() => {
    const root = rootRef.current;
    if (!root || !window.IntersectionObserver || !window.matchMedia) return;
    const motionPreference = window.matchMedia("(prefers-reduced-motion: reduce)");
    let intersectionObserver;
    let mutationObserver;
    const pending = new Set();

    function reveal(element) {
      element.classList.add("is-revealed");
    }

    function prepare(element) {
      if (pending.has(element)) return;
      element.style.removeProperty("--reveal-delay");
      element.style.removeProperty("--reveal-duration");
      // Content already on screen should never wait behind a reveal delay.
      const bounds = element.getBoundingClientRect();
      if (bounds.top < window.innerHeight && bounds.bottom > 0) {
        reveal(element);
      } else element.classList.remove("is-revealed");
      pending.add(element);
      intersectionObserver.observe(element);
    }

    function visit(node, callback) {
      if (!(node instanceof Element)) return;
      if (node.matches("[data-reveal]")) callback(node);
      node.querySelectorAll("[data-reveal]").forEach(callback);
    }

    function stopObservers() {
      intersectionObserver?.disconnect();
      mutationObserver?.disconnect();
      pending.clear();
      root.classList.remove("home-motion-ready");
    }

    function configureMotion() {
      stopObservers();
      if (motionPreference.matches) return;
      try {
        intersectionObserver = new IntersectionObserver(
          (entries) => {
            entries.forEach((entry) => {
              if (entry.isIntersecting) reveal(entry.target);
              else if (!entry.target.contains(document.activeElement)) {
                entry.target.classList.remove("is-revealed");
                entry.target.style.removeProperty("--reveal-delay");
                entry.target.style.removeProperty("--reveal-duration");
              }
            });
          },
          { threshold: 0, rootMargin: "0px" },
        );
        visit(root, prepare);
        mutationObserver = new MutationObserver((mutations) => {
          mutations.forEach((mutation) => {
            mutation.removedNodes.forEach((node) =>
              visit(node, (element) => {
                intersectionObserver.unobserve(element);
                pending.delete(element);
              }),
            );
            mutation.addedNodes.forEach((node) => visit(node, prepare));
          });
        });
        mutationObserver.observe(root, { childList: true, subtree: true });
        root.classList.add("home-motion-ready");
      } catch {
        // Progressive enhancement: content stays visible if setup fails.
        stopObservers();
      }
    }

    function revealFocusedContent(event) {
      let element = event.target.closest("[data-reveal]");
      while (element && root.contains(element)) {
        element.style.setProperty("--reveal-delay", "0ms");
        element.style.setProperty("--reveal-duration", "0ms");
        reveal(element);
        element = element.parentElement?.closest("[data-reveal]");
      }
    }

    configureMotion();
    motionPreference.addEventListener("change", configureMotion);
    root.addEventListener("focusin", revealFocusedContent);
    return () => {
      stopObservers();
      motionPreference.removeEventListener("change", configureMotion);
      root.removeEventListener("focusin", revealFocusedContent);
    };
  }, []);

  return rootRef;
}
