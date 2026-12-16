import { useId, useRef, useState } from "react";
import { Bold, Code2, Eye, Italic, List, Pencil, Quote } from "lucide-react";
import SafeMarkdown from "./SafeMarkdown.jsx";
export default function MarkdownEditor({
  value,
  onChange,
  label = "Nội dung",
  error,
  maxLength = 20000,
  trimForLength = false,
  textareaRef,
  placeholder,
  minRows = 10,
}) {
  const count = (text) => (trimForLength ? text.trim() : text).length;
  const ownRef = useRef(null);
  const ref = textareaRef || ownRef;
  const id = useId();
  const [preview, setPreview] = useState(false);
  const showingPreview = preview && !error;
  function insert(before, after = "") {
    const textarea = ref.current;
    if (!textarea) return;
    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const selected = value.slice(start, end) || "nội dung";
    const next = value.slice(0, start) + before + selected + after + value.slice(end);
    if (count(next) > maxLength) return;
    onChange(next);
    requestAnimationFrame(() => {
      textarea.focus();
      textarea.setSelectionRange(start + before.length, start + before.length + selected.length);
    });
  }
  return (
    <div className="workspace-editor">
      <div className="workspace-editor-top">
        <label htmlFor={id}>{label}</label>
        <div role="group" aria-label="Chế độ soạn thảo">
          <button type="button" aria-pressed={!showingPreview} onClick={() => setPreview(false)}>
            <Pencil size={13} />
            Soạn thảo
          </button>
          <button type="button" aria-pressed={showingPreview} onClick={() => setPreview(true)}>
            <Eye size={13} />
            Xem trước
          </button>
        </div>
      </div>
      {!showingPreview && (
        <div
          className="workspace-editor-toolbar"
          role="group"
          aria-label="Định dạng Markdown cơ bản"
        >
          {[
            { label: "In đậm", icon: Bold, before: "**", after: "**" },
            { label: "In nghiêng", icon: Italic, before: "*", after: "*" },
            { label: "Đoạn mã", icon: Code2, before: "\n```\n", after: "\n```\n" },
            { label: "Trích dẫn", icon: Quote, before: "\n> " },
            { label: "Danh sách", icon: List, before: "\n- " },
          ].map(({ label: title, icon: Icon, before, after }) => (
            <button
              key={title}
              type="button"
              aria-label={title}
              title={title}
              onClick={() => insert(before, after)}
            >
              <Icon size={15} />
            </button>
          ))}
          <span>Markdown cơ bản</span>
        </div>
      )}
      {showingPreview ? (
        <div className="workspace-editor-preview" aria-label={`Xem trước ${label}`}>
          {value.trim() ? (
            <SafeMarkdown content={value} />
          ) : (
            <p className="workspace-muted">Chưa có nội dung để xem trước.</p>
          )}
        </div>
      ) : (
        <textarea
          id={id}
          ref={ref}
          value={value}
          onChange={(event) => onChange(event.target.value)}
          rows={minRows}
          maxLength={trimForLength ? undefined : maxLength}
          placeholder={placeholder || "Mô tả bối cảnh, điều bạn đã thử và kết quả mong đợi…"}
          aria-invalid={!!error}
          aria-describedby={error ? `${id}-error` : undefined}
        />
      )}
      <div className="workspace-editor-bottom">
        <span>HTML được hiển thị như văn bản.</span>
        <span>
          {count(value).toLocaleString("vi-VN")} / {maxLength.toLocaleString("vi-VN")}
        </span>
      </div>
      {error && (
        <p id={`${id}-error`} className="workspace-error" role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
