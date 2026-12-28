import { useState } from "react";
import { FileText } from "lucide-react";
import { request } from "@/services/liveApi.js";

export default function CourseAttachments({ courseId, attachments, token }) {
  const [pending, setPending] = useState(null);
  const [error, setError] = useState("");
  const [fallback, setFallback] = useState(null);

  async function openFile(file) {
    const tab = window.open("about:blank", "_blank");
    if (tab) tab.opener = null;
    setPending(file.id);
    setError("");
    setFallback(null);
    try {
      const result = await request(`/courses/${courseId}/attachments/${file.id}/access`, { token });
      if (tab && !tab.closed) tab.location.replace(result.url);
      else setFallback({ id: file.id, url: result.url });
    } catch (failure) {
      tab?.close();
      setError(failure.message);
    } finally {
      setPending(null);
    }
  }

  return (
    <>
      <h2>Tài liệu khóa học</h2>
      {attachments.length === 0 && (
        <p className="live-lesson-empty">
          <FileText size={20} aria-hidden="true" />
          Khóa học chưa có tài liệu đính kèm.
        </p>
      )}
      {error && <p role="alert">{error}</p>}
      {attachments.map((file) => (
        <div key={file.id} className="live-attachment-row">
          <span>
            <FileText size={24} aria-hidden="true" />
          </span>
          <div>
            <strong>{file.originalName}</strong>
            <p>PDF</p>
          </div>
          {fallback?.id === file.id ? (
            <a
              className="home-button course-design-secondary"
              href={fallback.url}
              target="_blank"
              rel="noreferrer"
            >
              Mở PDF
            </a>
          ) : (
            <button
              type="button"
              className="home-button course-design-secondary"
              disabled={pending !== null}
              onClick={() => void openFile(file)}
            >
              {pending === file.id ? "Đang mở…" : "Mở PDF"}
            </button>
          )}
        </div>
      ))}
    </>
  );
}
