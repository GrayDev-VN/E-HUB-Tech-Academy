import { useId, useState } from "react";
import { Eye, EyeOff } from "lucide-react";

export default function AuthField({
  label,
  icon: Icon,
  error,
  action,
  type = "text",
  ...inputProps
}) {
  const id = useId();
  const [visible, setVisible] = useState(false);
  const isPassword = type === "password";
  const labelText = label.toLocaleLowerCase("vi");

  return (
    <div className="form-group">
      <div className="password-header">
        <label htmlFor={id}>{label}</label>
        {action}
      </div>
      <div className={`input-wrapper${isPassword ? " password-wrapper" : ""}`}>
        <Icon className="input-icon" aria-hidden="true" />
        <input
          {...inputProps}
          id={id}
          type={isPassword && visible ? "text" : type}
          aria-invalid={Boolean(error)}
          aria-describedby={`${id}-error`}
        />
        {isPassword && (
          <button
            className="password-toggle"
            type="button"
            aria-label={`${visible ? "Ẩn" : "Hiện"} ${labelText}`}
            aria-pressed={visible}
            onClick={() => setVisible((previous) => !previous)}
          >
            {visible ? <EyeOff size={20} /> : <Eye size={20} />}
          </button>
        )}
      </div>
      <span id={`${id}-error`} className="field-error" aria-live="polite">
        {error || ""}
      </span>
    </div>
  );
}
