import { useEffect, useRef } from "react";
import { createPortal } from "react-dom";
import { X } from "lucide-react";
import "./Dialog.css";
import DialogContext from "./DialogContext.js";

export default function Dialog({ onClose, children, label = "Tài khoản E-Hub", className = "" }) {
  const dialog = useRef(null);
  const startedOutside = useRef(false);

  useEffect(() => {
    const element = dialog.current;
    const previouslyFocused = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    element.showModal();
    element.querySelector("h1, h2")?.focus();
    document.body.style.overflow = "hidden";
    return () => {
      element.close();
      document.body.style.overflow = previousOverflow;
      previouslyFocused?.focus({ preventScroll: true });
    };
  }, []);

  function isOutside(event) {
    const bounds = dialog.current.getBoundingClientRect();
    return (
      event.clientX < bounds.left ||
      event.clientX > bounds.right ||
      event.clientY < bounds.top ||
      event.clientY > bounds.bottom
    );
  }

  return createPortal(
    <dialog
      className={`auth-dialog ${className}`}
      ref={dialog}
      aria-label={label}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onPointerDown={(event) => {
        startedOutside.current = event.target === dialog.current && isOutside(event);
      }}
      onClick={(event) => {
        if (event.target === dialog.current && startedOutside.current && isOutside(event))
          onClose();
      }}
    >
      <div className="auth-dialog-controls">
        <button
          className="auth-dialog-close"
          type="button"
          aria-label="Đóng cửa sổ"
          onClick={onClose}
        >
          <X size={20} aria-hidden="true" />
        </button>
      </div>
      <DialogContext.Provider value={dialog}>{children}</DialogContext.Provider>
    </dialog>,
    document.body,
  );
}
