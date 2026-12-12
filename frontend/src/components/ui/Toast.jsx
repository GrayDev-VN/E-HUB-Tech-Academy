import { useContext, useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { CircleAlert, Info, X } from "lucide-react";
import "./Toast.css";
import DialogContext from "./DialogContext.js";

export default function Toast({ notification, onDismiss }) {
  const dialog = useContext(DialogContext);
  const [leaving, setLeaving] = useState(false);

  useEffect(() => {
    const timer = window.setTimeout(() => setLeaving(true), 5000);
    return () => window.clearTimeout(timer);
  }, []);

  // Complete dismissal even when the user prefers reduced motion.
  useEffect(() => {
    if (!leaving) return;
    const timer = window.setTimeout(onDismiss, 240);
    return () => window.clearTimeout(timer);
  }, [leaving, onDismiss]);

  const Icon = notification.type === "error" ? CircleAlert : Info;
  return createPortal(
    <div
      className={`auth-toast auth-toast--${notification.type}${leaving ? " auth-toast--leaving" : ""}`}
    >
      <div className="auth-toast-icon">
        <Icon size={21} aria-hidden="true" />
      </div>
      <div
        className="auth-toast-copy"
        role={notification.type === "error" ? "alert" : "status"}
        aria-atomic="true"
      >
        <strong>{notification.title}</strong>
        <p>{notification.message}</p>
      </div>
      <button
        className="auth-toast-close"
        type="button"
        aria-label="Đóng thông báo"
        onClick={() => setLeaving(true)}
      >
        <X size={17} />
      </button>
      <span className="auth-toast-progress" aria-hidden="true" />
    </div>,
    dialog?.current ?? document.body,
  );
}
