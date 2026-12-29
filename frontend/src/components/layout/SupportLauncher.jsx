import { useState } from "react";
import { Headset } from "lucide-react";
import Dialog from "@/components/ui/Dialog.jsx";
import { submitSupportRequest } from "@/services/supportService.js";
import "./SupportLauncher.css";

export default function SupportLauncher({ user }) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button type="button" className="support-launcher" aria-label="Hỗ trợ"
        aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen(true)}>
        <Headset size={24} aria-hidden="true" />
        <span aria-hidden="true">Hỗ trợ</span>
      </button>
      {open && (
        <Dialog label="Liên hệ & hỗ trợ" className="support-dialog" onClose={() => setOpen(false)}>
          <SupportForm user={user} onClose={() => setOpen(false)} />
        </Dialog>
      )}
    </>
  );
}

function SupportForm({ user, onClose }) {
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState("");
  async function submit(event) {
    event.preventDefault();
    if (busy) return;
    const data = Object.fromEntries(new FormData(event.currentTarget));
    setBusy(true);
    setError("");
    try {
      await submitSupportRequest(data);
      setSent(true);
    } catch (failure) {
      setError(failure.message || "Chưa gửi được. Vui lòng thử lại.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="support-panel">
      <h2 tabIndex={-1}>Liên hệ &amp; hỗ trợ</h2>
      {sent ? (
        <>
          <p role="status">E-HUB đã tiếp nhận yêu cầu của bạn. Bạn không cần gửi lại.</p>
          <button type="button" className="login-button" onClick={onClose}>Đóng</button>
        </>
      ) : (
        <>
          <p>Bạn cần E-HUB giúp gì?</p>
          <form onSubmit={submit} aria-busy={busy}>
            <fieldset disabled={busy}>
              <label>Họ tên<input name="name" autoComplete="name" maxLength={255} defaultValue={user?.displayName} required /></label>
              <label>Email nhận phản hồi<input name="email" type="email" autoComplete="email" maxLength={320} defaultValue={user?.email} required /></label>
              <label>Chủ đề<select name="topic" defaultValue="other">
                <option value="course">Tư vấn khóa học</option>
                <option value="account">Tài khoản</option>
                <option value="learning">Sự cố khi học</option>
                <option value="other">Nội dung khác</option>
              </select></label>
              <label>Nội dung<textarea name="message" rows={4} maxLength={4000} required /></label>
              <button type="submit" className="login-button">{busy ? "Đang gửi…" : "Gửi yêu cầu"}</button>
            </fieldset>
          </form>
          {error && <p role="alert" className="support-error">{error}</p>}
        </>
      )}
    </section>
  );
}
