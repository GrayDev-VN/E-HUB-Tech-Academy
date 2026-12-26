import { useState } from "react";

export function AdminSettings({ api, data, notify }) {
  const [values, setValues] = useState(data);
  const [saved, setSaved] = useState(data);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const dirty = values.welcomeEmail !== saved.welcomeEmail ||
    Number(values.passwordResetMinutes) !== saved.passwordResetMinutes;

  async function save(event) {
    event.preventDefault();
    if (!dirty || busy) return;
    setBusy(true);
    setError("");
    try {
      const result = await api("/admin/settings", {
        method: "PUT",
        body: { ...values, passwordResetMinutes: Number(values.passwordResetMinutes) },
      });
      setValues(result);
      setSaved(result);
      notify("Đã lưu cấu hình email.");
    } catch (failure) {
      setError(failure.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>Cài đặt email</h1>
      <section className="admin-panel admin-settings">
        <form onSubmit={save} aria-busy={busy}>
          <label className="admin-setting">
            <span><strong>Email chào mừng</strong><small>Gửi sau khi người dùng xác thực email.</small></span>
            <input type="checkbox" checked={values.welcomeEmail} disabled={busy}
              onChange={(event) => setValues({ ...values, welcomeEmail: event.target.checked })} />
          </label>
          <label className="admin-setting">
            <span><strong>Thời hạn link đặt lại mật khẩu</strong><small>Từ 15 đến 60 phút, áp dụng cho link gửi sau khi lưu.</small></span>
            <input type="number" min={15} max={60} step={1} required disabled={busy}
              value={values.passwordResetMinutes}
              onChange={(event) => setValues({ ...values, passwordResetMinutes: event.target.value })} />
          </label>
          {error && <p role="alert">{error}</p>}
          <button className="primary" type="submit" disabled={busy || !dirty}>
            {busy ? "Đang lưu…" : "Lưu thay đổi"}
          </button>
        </form>
      </section>
    </>
  );
}
