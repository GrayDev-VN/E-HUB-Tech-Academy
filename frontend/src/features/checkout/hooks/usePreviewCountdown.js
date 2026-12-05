import { useEffect, useState } from "react";
import { remainingSeconds } from "../utils/checkoutPreview.js";

export default function usePreviewCountdown(expiresAt, active, onExpire) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (!active) return;
    function tick() {
      const current = Date.now();
      setNow(current);
      if (remainingSeconds(expiresAt, current) === 0) onExpire();
    }
    tick();
    const interval = window.setInterval(tick, 1000);
    return () => window.clearInterval(interval);
  }, [expiresAt, active, onExpire]);
  return remainingSeconds(expiresAt, now);
}
