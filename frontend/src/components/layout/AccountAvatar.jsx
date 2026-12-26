import { useEffect, useId, useRef, useState } from "react";
import { CircleCheck, Eye, EyeOff, KeyRound, LockKeyhole, UserRound } from "lucide-react";
import Dialog from "@/components/ui/Dialog.jsx";
import "./AccountAvatar.css";

const utf8Encoder = new TextEncoder();

function byteLength(value) {
  return utf8Encoder.encode(value).length;
}

function PasswordField({ id, label, value, onChange, onBlur, error, autoComplete, disabled, placeholder }) {
  const [visible, setVisible] = useState(false);
  const labelText = label.toLocaleLowerCase("vi");

  return (
    <div className="account-password-field">
      <label htmlFor={id}>{label}</label>
      <div className="account-password-input">
        <LockKeyhole className="account-password-lead-icon" size={16} aria-hidden="true" />
        <input
          id={id}
          type={visible ? "text" : "password"}
          value={value}
          onChange={onChange}
          onBlur={onBlur}
          placeholder={placeholder}
          autoComplete={autoComplete}
          maxLength={72}
          disabled={disabled}
          aria-invalid={Boolean(error)}
          aria-describedby={error ? `${id}-error` : undefined}
        />
        <button
          type="button"
          className="account-password-toggle"
          aria-label={`${visible ? "Ẩn" : "Hiện"} ${labelText}`}
          aria-pressed={visible}
          onClick={() => setVisible((previous) => !previous)}
          disabled={disabled}
        >
          {visible ? <EyeOff size={18} aria-hidden="true" /> : <Eye size={18} aria-hidden="true" />}
        </button>
      </div>
      {error && (
        <p id={`${id}-error`} className="account-field-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}

function validateChangePassword({ currentPassword, newPassword, confirmPassword }) {
  const errors = {};
  if (!currentPassword) {
    errors.currentPassword = "Vui lòng nhập mật khẩu hiện tại.";
  } else if (byteLength(currentPassword) > 72) {
    errors.currentPassword = "Mật khẩu vượt quá giới hạn 72 byte.";
  }

  if (!newPassword) {
    errors.newPassword = "Vui lòng nhập mật khẩu mới.";
  } else if (newPassword.length < 8) {
    errors.newPassword = "Mật khẩu mới cần tối thiểu 8 ký tự.";
  } else if (!newPassword.trim()) {
    errors.newPassword = "Mật khẩu mới không được chỉ chứa khoảng trắng.";
  } else if (byteLength(newPassword) > 72) {
    errors.newPassword = "Mật khẩu mới vượt quá giới hạn 72 byte.";
  } else if (currentPassword && newPassword === currentPassword) {
    errors.newPassword = "Mật khẩu mới cần khác mật khẩu hiện tại.";
  }

  if (!confirmPassword) {
    errors.confirmPassword = "Vui lòng nhập lại mật khẩu mới.";
  } else if (confirmPassword !== newPassword) {
    errors.confirmPassword = "Mật khẩu xác nhận chưa khớp.";
  }
  return errors;
}

export function ChangePasswordDialog({ session, onClose, onRequireLogin }) {
  const formId = useId();
  const [values, setValues] = useState({
    currentPassword: "",
    newPassword: "",
    confirmPassword: "",
  });
  const [touched, setTouched] = useState({});
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [done, setDone] = useState(false);

  const errors = validateChangePassword(values);
  const hasErrors = Object.keys(errors).length > 0;

  function updateField(name, nextValue) {
    setValues((previous) => ({ ...previous, [name]: nextValue }));
    setError("");
  }

  function finishAndSignIn() {
    session.clear?.();
    onClose();
    onRequireLogin?.();
  }

  function handleClose() {
    if (done) {
      finishAndSignIn();
      return;
    }
    onClose();
  }

  async function submit(event) {
    event.preventDefault();
    setTouched({ currentPassword: true, newPassword: true, confirmPassword: true });
    if (hasErrors || saving) return;

    setSaving(true);
    setError("");
    try {
      await session.updateProfile(
        {
          displayName: session.user.displayName,
          fullName: session.user.fullName || "",
          email: session.user.email,
          currentPassword: values.currentPassword,
          newPassword: values.newPassword,
        },
        false,
      );
      setDone(true);
    } catch (failure) {
      setError(failure.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <Dialog onClose={handleClose} label="Đổi mật khẩu" className="account-password-modal">
      {done ? (
        <div className="account-password-dialog account-password-success">
          <span className="account-password-icon is-success">
            <CircleCheck size={24} aria-hidden="true" />
          </span>
          <h2 tabIndex={-1}>Đã đổi mật khẩu</h2>
          <p>
            Mật khẩu tài khoản đã được cập nhật. Vì lý do bảo mật, phiên đăng nhập hiện tại đã hết
            hiệu lực — vui lòng đăng nhập lại bằng mật khẩu mới.
          </p>
          <button type="button" className="ehub-btn-primary" onClick={finishAndSignIn}>
            Đăng nhập lại
          </button>
        </div>
      ) : (
        <form className="account-password-dialog" onSubmit={submit} noValidate aria-busy={saving}>
          <span className="account-password-icon">
            <KeyRound size={22} aria-hidden="true" />
          </span>
          <h2 tabIndex={-1}>Đổi mật khẩu</h2>
          <p>
            Nhập mật khẩu hiện tại để xác nhận. Sau khi cập nhật, bạn sẽ cần đăng nhập lại bằng mật
            khẩu mới.
          </p>
          <PasswordField
            id={`${formId}-current-password`}
            label="Mật khẩu hiện tại"
            value={values.currentPassword}
            onChange={(event) => updateField("currentPassword", event.target.value)}
            onBlur={() => setTouched((previous) => ({ ...previous, currentPassword: true }))}
            error={touched.currentPassword ? errors.currentPassword : ""}
            autoComplete="current-password"
            placeholder="Nhập mật khẩu hiện tại"
            disabled={saving}
          />
          <PasswordField
            id={`${formId}-new-password`}
            label="Mật khẩu mới"
            value={values.newPassword}
            onChange={(event) => updateField("newPassword", event.target.value)}
            onBlur={() => setTouched((previous) => ({ ...previous, newPassword: true }))}
            error={touched.newPassword ? errors.newPassword : ""}
            autoComplete="new-password"
            placeholder="Tối thiểu 8 ký tự"
            disabled={saving}
          />
          <PasswordField
            id={`${formId}-confirm-password`}
            label="Xác nhận mật khẩu mới"
            value={values.confirmPassword}
            onChange={(event) => updateField("confirmPassword", event.target.value)}
            onBlur={() => setTouched((previous) => ({ ...previous, confirmPassword: true }))}
            error={touched.confirmPassword ? errors.confirmPassword : ""}
            autoComplete="new-password"
            placeholder="Nhập lại mật khẩu mới"
            disabled={saving}
          />
          {error && (
            <p className="account-dialog-alert" role="alert">
              {error}
            </p>
          )}
          <div className="account-dialog-actions">
            <button type="button" className="ehub-btn-secondary" onClick={onClose} disabled={saving}>
              Hủy
            </button>
            <button type="submit" className="ehub-btn-primary" disabled={saving}>
              {saving ? "Đang cập nhật…" : "Cập nhật mật khẩu"}
            </button>
          </div>
        </form>
      )}
    </Dialog>
  );
}

export default function AccountAvatar({ user, session, onOpenAuth }) {
  const [changingPassword, setChangingPassword] = useState(false);
  const [open, setOpen] = useState(false);
  const root = useRef(null);
  const trigger = useRef(null);
  const canChangePassword = Boolean(session?.updateProfile);

  useEffect(() => {
    if (!open) return;
    function outside(event) {
      if (!root.current?.contains(event.target)) setOpen(false);
    }
    document.addEventListener("pointerdown", outside);
    return () => document.removeEventListener("pointerdown", outside);
  }, [open]);

  return (
    <div
      className="account-dropdown"
      ref={root}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false);
      }}
      onKeyDown={(event) => {
        if (open && event.key === "Escape") {
          event.stopPropagation();
          setOpen(false);
          trigger.current?.focus();
        }
      }}
    >
      <button
        type="button"
        className="account-avatar"
        ref={trigger}
        aria-expanded={open}
        aria-label={`Tài khoản của ${user.displayName}`}
        onClick={() => setOpen((previous) => !previous)}
      >
        {user.avatarUrl ? (
          <img className="profile-avatar-image" src={user.avatarUrl} alt="" />
        ) : (
          <UserRound size={20} aria-hidden="true" />
        )}
      </button>
      {open && (
        <div className="account-dropdown-panel">
          <div className="account-dropdown-user">
            <strong>{user.displayName}</strong>
            {user.email && <small>{user.email}</small>}
          </div>
          <a href="/profile" onClick={() => setOpen(false)}>
            Tài khoản của tôi
          </a>
          {canChangePassword && (
            <button
              type="button"
              onClick={() => {
                setOpen(false);
                setChangingPassword(true);
              }}
            >
              Đổi mật khẩu
            </button>
          )}
        </div>
      )}
      {changingPassword && canChangePassword && (
        <ChangePasswordDialog
          session={session}
          onClose={() => setChangingPassword(false)}
          onRequireLogin={() => onOpenAuth?.("login")}
        />
      )}
    </div>
  );
}
