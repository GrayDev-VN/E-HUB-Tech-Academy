import { useState } from "react";
import { Clock3, Pencil, Plus, Save, Trash2 } from "lucide-react";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { timestampLabel } from "@/lib/dateTime.js";
import { validateContent } from "@/lib/validation.js";
export default function LearningNotes({ workspace, courseId, videoId, time, onSeek }) {
  const [content, setContent] = useState("");
  const [editing, setEditing] = useState(null);
  const [timestamp, setTimestamp] = useState(null);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [deleting, setDeleting] = useState(null);
  const notes = workspace.notes
    .filter((n) => n.courseId === courseId && n.videoId === videoId)
    .sort((a, b) => a.timestampSeconds - b.timestampSeconds);
  function reset() {
    setContent("");
    setEditing(null);
    setTimestamp(null);
    setError("");
  }
  function submit(e) {
    e.preventDefault();
    const message = validateContent(content, 2000);
    setError(message);
    if (message) return;
    workspace.saveNote(
      { courseId, videoId, timestampSeconds: timestamp ?? Math.floor(time), content },
      editing,
    );
    reset();
    setFeedback(editing ? "Đã sửa ghi chú mẫu." : "Đã thêm ghi chú mẫu cho video này.");
  }
  return (
    <div className="learning-notes">
      <div className="workspace-section-heading">
        <h2>Ghi chú cá nhân</h2>
        <span>{notes.length} ghi chú mẫu</span>
      </div>
      <form className="workspace-panel" onSubmit={submit}>
        <label className="learning-note-label" htmlFor="learning-note">
          {editing ? "Chỉnh sửa ghi chú" : "Điều bạn muốn ghi nhớ"}
        </label>
        <button
          type="button"
          className="learning-note-time"
          onClick={() => setTimestamp(Math.floor(time))}
        >
          <Clock3 size={14} />
          {timestampLabel(timestamp ?? time)} · Chọn thời điểm hiện tại
        </button>
        <textarea
          id="learning-note"
          value={content}
          onChange={(e) => {
            setContent(e.target.value);
            setError("");
          }}
          maxLength={2000}
          rows={4}
          placeholder="Ghi lại ý chính hoặc phần cần xem lại…"
          aria-invalid={!!error}
          aria-describedby={error ? "learning-note-error" : undefined}
        />
        {error && (
          <p id="learning-note-error" className="workspace-error" role="alert">
            {error}
          </p>
        )}
        <div className="workspace-form-actions">
          {editing && (
            <button type="button" className="home-button home-button-secondary" onClick={reset}>
              Hủy sửa
            </button>
          )}
          <button type="submit" className="home-button home-button-primary">
            {editing ? <Save size={15} /> : <Plus size={15} />}
            {editing ? "Lưu thay đổi" : "Thêm ghi chú mẫu"}
          </button>
        </div>
        <p className="workspace-feedback" role="status">
          {feedback}
        </p>
      </form>
      {notes.length ? (
        notes.map((note) => (
          <article className="workspace-panel learning-note-card" key={note.id}>
            <button
              type="button"
              className="learning-note-time"
              onClick={() => onSeek(note.timestampSeconds)}
            >
              <Clock3 size={13} />
              {timestampLabel(note.timestampSeconds)} · Đến thời điểm này
            </button>
            <p>{note.content}</p>
            <div className="workspace-inline-actions">
              <button
                type="button"
                onClick={() => {
                  setEditing(note.id);
                  setContent(note.content);
                  setTimestamp(note.timestampSeconds);
                  setError("");
                  document.getElementById("learning-note")?.focus();
                }}
              >
                <Pencil size={13} />
                Sửa
              </button>
              <button type="button" onClick={() => setDeleting(note.id)}>
                <Trash2 size={13} />
                Xóa
              </button>
            </div>
          </article>
        ))
      ) : (
        <div className="workspace-empty">
          <Pencil size={28} />
          <h3>Giữ lại điều bạn vừa hiểu</h3>
          <p>Ghi chú đầu tiên sẽ xuất hiện ở đây, gắn với thời điểm video.</p>
        </div>
      )}
      {deleting && (
        <ConfirmActionDialog
          title="Xóa ghi chú này?"
          description="Ghi chú sẽ bị xóa khỏi phiên mẫu của bạn."
          onClose={() => setDeleting(null)}
          onConfirm={() => {
            workspace.deleteNote(deleting);
            if (editing === deleting) reset();
            setDeleting(null);
          }}
        />
      )}
    </div>
  );
}
