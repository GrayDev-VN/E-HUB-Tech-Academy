import { useContext, useEffect, useId, useRef } from "react";
import AuthBranding from "./AuthBranding.jsx";
import Toast from "@/components/ui/Toast.jsx";
import "./AuthLayout.css";
import DialogContext from "@/components/ui/DialogContext.js";

export default function AuthLayout({
  title,
  description,
  notification,
  onDismiss,
  children,
  variant = "login",
}) {
  const dialog = useContext(DialogContext);
  const Surface = dialog ? "div" : "main";
  const headingId = useId();
  const heading = useRef(null);

  useEffect(() => {
    document.title = `${title} | E-Hub Tech Academy`;
    // Announce the new screen to keyboard and screen reader users.
    heading.current?.focus();
  }, [title]);

  return (
    <div className="auth-screen">
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={onDismiss} />
      )}
      <Surface className={`login-page auth-layout--${variant}`}>
        <AuthBranding />
        <section className="login-content" aria-labelledby={headingId}>
          <div className="login-content-inner auth-panel">
            <h1 id={headingId} ref={heading} tabIndex={-1}>
              {title}
            </h1>
            <p>{description}</p>
            {children}
          </div>
        </section>
      </Surface>
    </div>
  );
}
