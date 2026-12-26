import { useEffect, useState } from "react";
import { Clock3, Pencil, Plus, Save, Trash2 } from "lucide-react";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { timestampLabel } from "@/lib/dateTime.js";
import { validateContent } from "@/lib/validation.js";
import { request } from "@/services/liveApi.js";
import "./LearningActivity.css";

export default function LearningNotes({ session, videoId, time, onSeek }) {
  const [notes, setNotes] = useState([]);
  const [content, setContent] = useState("");
  const [editing, setEditing] = useState(null);
  const [timestamp, setTimestamp] = useState(null);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [deleting, setDeleting] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    request(`/me/course-videos/${videoId}/notes`, { token: session?.token, signal: controller.signal })
      .then((items) => { if (!controller.signal.aborted) setNotes(items); })
      .catch((loadError) => { if (!controller.signal.aborted) setError(loadError.message); });
    return () => controller.abort();
  }, [videoId, session?.token]);

  function reset() {
    setContent(""); setEditing(null); setTimestamp(null); setError("");
  }

  async function submit(event) {
    event.preventDefault();
    const message = validateContent(content, 2000);
    setError(message);
    if (message) return;
    setBusy(true); setFeedback("");
    const payload = { timestampSeconds: timestamp ?? Math.floor(time), content: content.trim() };
    try {
      const saved = await request(`/me/course-videos/${videoId}/notes${editing ? `/${editing}` : ""}`, {
        token: session?.token, method: editing ? "PATCH" : "POST", body: payload,
      });
      setNotes((current) => [...current.filter((note) => note.id !== saved.id), saved]
        .sort((a, b) => a.timestampSeconds - b.timestampSeconds));
      setFeedback(editing ? "Đã cập nhật ghi chú." : "Đã lưu ghi chú vào tài khoản của bạn.");
      reset();
    } catch (saveError) { setError(saveError.message); }
    finally { setBusy(false); }
  }

  async function deleteNote(noteId) {
    try {
      await request(`/me/course-videos/${videoId}/notes/${noteId}`, { token: session?.token, method: "DELETE" });
      setNotes((current) => current.filter((note) => note.id !== noteId));
      if (editing === noteId) reset();
    } catch (deleteError) { setError(deleteError.message); }
    finally { setDeleting(null); }
  }

  return (
    <div className="learning-notes">
      <div className="workspace-section-heading"><h2>Ghi chú cá nhân</h2><span>{notes.length} ghi chú</span></div>
      <form className="workspace-panel" onSubmit={submit}>
        <label className="learning-note-label" htmlFor="learning-note">{editing ? "Chỉnh sửa ghi chú" : "Điều bạn muốn ghi nhớ"}</label>
        <button type="button" className="learning-note-time" onClick={() => setTimestamp(Math.floor(time))}>
          <Clock3 size={14} /> {timestampLabel(timestamp ?? time)} · Chọn thời điểm hiện tại
        </button>
        <textarea id="learning-note" value={content} onChange={(event) => { setContent(event.target.value); setError(""); }} maxLength={2000} rows={4} placeholder="Ghi lại ý chính hoặc phần cần xem lại…" aria-invalid={!!error} />
        {error && <p className="workspace-error" role="alert">{error}</p>}
        <div className="workspace-form-actions">
          {editing && <button type="button" className="home-button home-button-secondary" onClick={reset}>Hủy sửa</button>}
          <button type="submit" className="home-button home-button-primary" disabled={busy}>
            {editing ? <Save size={15} /> : <Plus size={15} />}{busy ? "Đang lưu…" : editing ? "Lưu thay đổi" : "Thêm ghi chú"}
          </button>
        </div>
        <p className="workspace-feedback" role="status">{feedback}</p>
      </form>
      {notes.map((note) => (
        <article className="workspace-panel learning-note-card" key={note.id}>
          <button type="button" className="learning-note-time" onClick={() => onSeek(note.timestampSeconds)}><Clock3 size={13} />{timestampLabel(note.timestampSeconds)} · Đến thời điểm này</button>
          <p>{note.content}</p>
          <div className="workspace-inline-actions">
            <button type="button" onClick={() => { setEditing(note.id); setContent(note.content); setTimestamp(note.timestampSeconds); setFeedback(""); document.getElementById("learning-note")?.focus(); }}><Pencil size={13} />Sửa</button>
            <button type="button" onClick={() => setDeleting(note.id)}><Trash2 size={13} />Xóa</button>
          </div>
        </article>
      ))}
      {!notes.length && !error && <div className="workspace-empty"><Pencil size={28} /><h3>Giữ lại điều bạn vừa hiểu</h3><p>Ghi chú sẽ được lưu riêng trong tài khoản của bạn.</p></div>}
      {deleting && <ConfirmActionDialog title="Xóa ghi chú này?" description="Ghi chú sẽ bị xóa khỏi tài khoản của bạn." onClose={() => setDeleting(null)} onConfirm={() => deleteNote(deleting)} />}
    </div>
  );
}
