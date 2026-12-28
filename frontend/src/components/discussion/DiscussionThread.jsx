import { useId, useRef, useState } from "react";
import { MessageCircle, Pencil, Reply, Send, Trash2, X } from "lucide-react";
import MarkdownEditor from "@/components/editor/MarkdownEditor.jsx";
import SafeMarkdown from "@/components/editor/SafeMarkdown.jsx";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { timeLabel } from "@/lib/dateTime.js";
import useCourseComments from "./useCourseComments.js";
import { validateContent } from "@/lib/validation.js";
import "./CourseDiscussion.css";

function CourseCommentField({ label, value, onChange, error, textareaRef }) {
  const errorId = useId();
  return (
    <>
      <textarea
        className="course-comment-input"
        ref={textareaRef}
        aria-label={label}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? errorId : undefined}
        placeholder={
          label === "Viết bình luận" ? "Đặt câu hỏi hoặc chia sẻ điều bạn vừa học…" : label
        }
        rows={3}
        maxLength={2000}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
      {error && (
        <p className="workspace-error" id={errorId} role="alert">
          {error}
        </p>
      )}
    </>
  );
}

export default function DiscussionThread({ workspace, scope, targetId, onOpenAuth, session }) {
  const isCourse = scope === "course";
  const remote = isCourse && /^[0-9a-f]{8}-[0-9a-f-]{27}$/i.test(targetId);
  const api = useCourseComments(targetId, remote, session);
  return (
    <DiscussionView
      key={targetId}
      workspace={remote ? api : workspace}
      remote={remote}
      scope={scope}
      targetId={targetId}
      onOpenAuth={onOpenAuth}
    />
  );
}

export function DiscussionView({ workspace, remote, scope, targetId, onOpenAuth }) {
  const isCourse = scope === "course";
  const realForum = scope === "forum";
  const loading = remote && workspace.loading;
  const loadError = remote && workspace.error;
  const maxLength = isCourse ? 2000 : 5000;
  const replies = workspace.replies.filter((r) => r.scope === scope && r.targetId === targetId);
  const [parent, setParent] = useState(null);
  const [content, setContent] = useState("");
  const [error, setError] = useState("");
  const [editing, setEditing] = useState(null);
  const [editContent, setEditContent] = useState("");
  const [editError, setEditError] = useState("");
  const [deleting, setDeleting] = useState(null);
  const [feedback, setFeedback] = useState("");
  const [page, setPage] = useState(0);
  const [sending, setSending] = useState(false);
  const editor = useRef(null);
  const Field = isCourse ? CourseCommentField : MarkdownEditor;
  const noun = isCourse ? "bình luận" : "phản hồi";
  const canWrite = (!remote && !realForum) || Boolean(workspace.currentUser);
  const roots = replies.filter((r) => !r.parentId);
  const safePage = Math.min(page, Math.max(0, Math.ceil(roots.length / 5) - 1));
  async function submit(event) {
    event.preventDefault();
    if (sending) return;
    const text = isCourse ? content.trim() : content;
    const message = validateContent(text, maxLength);
    setError(message);
    if (message) {
      editor.current?.focus();
      return;
    }
    setSending(true);
    try {
      await workspace.addReply(scope, targetId, text, parent?.id);
    } catch (e) {
      setError(e.message);
      return;
    } finally {
      setSending(false);
    }
    setContent("");
    setParent(null);
    setFeedback(`Đã gửi ${noun}.`);
    setPage(parent ? safePage : remote ? 0 : Math.floor(roots.length / 5));
  }
  async function edit(event, id) {
    event.preventDefault();
    const text = isCourse ? editContent.trim() : editContent;
    const message = validateContent(text, maxLength);
    setEditError(message);
    if (message) return;
    try {
      await workspace.editReply(id, text);
    } catch (e) {
      setEditError(e.message);
      return;
    }
    setEditing(null);
    setFeedback(`Đã cập nhật ${noun}.`);
  }
  function renderReply(reply, nested = false) {
    const own = Boolean(workspace.currentUser) && reply.author.id === workspace.currentUser.id;
    const moderate =
      remote && workspace.currentUser?.role === "ADMIN" && reply.author.role === "LEARNER";
    return (
      <article key={reply.id} className={`workspace-reply${nested ? " is-nested" : ""}`}>
        <div className="workspace-author">
          <span aria-hidden="true">{reply.author.initials}</span>
          <div>
            <strong>{reply.author.name}</strong>
            {remote && reply.author.role === "ADMIN" && (
              <span className="comment-staff">Quản trị viên</span>
            )}
            <small>
              {timeLabel(reply.createdAt)}
              {reply.editedByAdmin
                ? " · Quản trị viên đã chỉnh sửa"
                : reply.updatedAt && reply.updatedAt !== reply.createdAt
                  ? " · đã chỉnh sửa"
                  : ""}
            </small>
          </div>
          {(own || moderate) && (
            <div className="workspace-inline-actions">
              <button
                type="button"
                aria-label={
                  own ? "Sửa " + noun + " của bạn" : "Sửa bình luận của " + reply.author.name
                }
                onClick={() => {
                  setEditing(reply.id);
                  setEditContent(reply.content);
                  setEditError("");
                }}
              >
                <Pencil size={14} />
              </button>
              {own && (
                <button
                  type="button"
                  aria-label={`Xóa ${noun} của bạn`}
                  onClick={() => setDeleting(reply.id)}
                >
                  <Trash2 size={14} />
                </button>
              )}
            </div>
          )}
        </div>
        {editing === reply.id ? (
          <form onSubmit={(e) => edit(e, reply.id)}>
            {moderate && (
              <p className="course-comment-muted">
                Sau khi lưu, bình luận của {reply.author.name} sẽ có nhãn “Quản trị viên đã chỉnh
                sửa”.
              </p>
            )}
            <Field
              label={`Sửa ${noun}`}
              value={editContent}
              onChange={(v) => {
                setEditContent(v);
                setEditError("");
              }}
              error={editError}
              maxLength={maxLength}
              trimForLength={isCourse}
              minRows={5}
            />
            <div className="workspace-form-actions">
              <button
                type="button"
                className="home-button home-button-secondary"
                onClick={() => setEditing(null)}
              >
                Hủy
              </button>
              <button type="submit" className="home-button home-button-primary">
                Lưu {noun}
              </button>
            </div>
          </form>
        ) : (
          <SafeMarkdown content={reply.content} />
        )}
        {canWrite && (
          <button
            className="home-text-button workspace-reply-action"
            type="button"
            onClick={() => {
              setParent(replies.find((r) => r.id === reply.parentId) || reply);
              requestAnimationFrame(() => editor.current?.focus());
            }}
          >
            <Reply size={14} aria-hidden="true" />
            Trả lời
          </button>
        )}
        {!nested && replies.filter((r) => r.parentId === reply.id).map((r) => renderReply(r, true))}
      </article>
    );
  }
  const currentName = workspace.currentUser?.displayName || workspace.currentUser?.name || "";
  const initials =
    currentName
      .trim()
      .split(/\s+/)
      .slice(-2)
      .map((word) => word[0])
      .join("") || "?";
  const composer = !canWrite ? (
    <section className="workspace-panel workspace-reply-form">
      <h3>Tham gia thảo luận</h3>
      <p>Đăng nhập để gửi {noun}.</p>
      <button
        className="home-button home-button-primary"
        type="button"
        onClick={() => onOpenAuth?.("login")}
      >
        Đăng nhập
      </button>
    </section>
  ) : (
    !loading &&
    !loadError && (
      <form className="workspace-panel workspace-reply-form" onSubmit={submit} aria-busy={sending}>
        {isCourse && (
          <span className="course-comment-avatar" aria-hidden="true">
            {initials}
          </span>
        )}
        <div className={isCourse ? "course-comment-compose-body" : undefined}>
          {!isCourse && <h3>Đóng góp câu trả lời hoặc thảo luận</h3>}
          {parent && (
            <div className="workspace-reply-target">
              Đang trả lời {parent.author.name}
              <button
                type="button"
                onClick={() => setParent(null)}
                aria-label="Hủy trả lời người này"
              >
                <X size={15} />
              </button>
            </div>
          )}
          <Field
            key={parent?.id || "root"}
            textareaRef={editor}
            value={content}
            onChange={(value) => {
              setContent(value);
              setError("");
            }}
            error={error}
            label={isCourse ? "Viết bình luận" : "Nội dung phản hồi"}
            maxLength={maxLength}
            minRows={6}
          />
          <div className="workspace-form-actions">
            <span>
              {isCourse
                ? `${content.trim().length}/${maxLength}`
                : "Phản hồi sẽ được lưu vào diễn đàn."}
            </span>
            <button
              className="home-button home-button-primary"
              type="submit"
              disabled={sending || (isCourse && !content.trim())}
            >
              <Send size={15} aria-hidden="true" />
              {sending ? "Đang gửi…" : `Gửi ${noun}`}
            </button>
          </div>
          <p role="status" className="workspace-feedback">
            {feedback}
          </p>
        </div>
      </form>
    )
  );
  return (
    <section
      className={`workspace-thread${isCourse ? " workspace-thread--course" : ""}`}
      aria-label={isCourse ? "Bình luận khóa học" : "Phản hồi và thảo luận"}
    >
      <div className="workspace-section-heading">
        {isCourse ? (
          <h2>Bình luận {!loading && !loadError && <span>{replies.length}</span>}</h2>
        ) : (
          <h2>
            <MessageCircle size={21} />
            Trao đổi &amp; phản hồi <span>{replies.length}</span>
          </h2>
        )}
        {!isCourse && <small>Diễn đàn E-HUB</small>}
      </div>
      {isCourse && composer}
      {loading ? (
        <p role="status">Đang tải bình luận…</p>
      ) : loadError ? (
        <p role="alert">{loadError}</p>
      ) : roots.length ? (
        roots.slice(safePage * 5, safePage * 5 + 5).map((r) => renderReply(r))
      ) : isCourse ? (
        <p className="course-comment-muted">Chưa có bình luận nào. Hãy bắt đầu cuộc thảo luận!</p>
      ) : (
        <div className="workspace-empty">
          <MessageCircle size={28} />
          <h3>Bắt đầu một cuộc trao đổi</h3>
          <p>Chia sẻ câu hỏi hoặc góc nhìn của bạn về nội dung này.</p>
        </div>
      )}
      {roots.length > 5 && (
        <div className="workspace-pagination">
          <button type="button" disabled={safePage === 0} onClick={() => setPage(safePage - 1)}>
            Trước
          </button>
          <span>
            {safePage + 1} / {Math.ceil(roots.length / 5)}
          </span>
          <button
            type="button"
            disabled={(safePage + 1) * 5 >= roots.length}
            onClick={() => setPage(safePage + 1)}
          >
            Tiếp
          </button>
        </div>
      )}
      {!isCourse && composer}
      {deleting && (
        <ConfirmActionDialog
          title={`Xóa ${noun} này?`}
          confirmLabel={`Xóa ${noun}`}
          description={
            remote
              ? "Bình luận và nhánh trả lời sẽ được ẩn."
              : "Các phản hồi con cũng sẽ được ẩn khỏi diễn đàn."
          }
          onClose={() => setDeleting(null)}
          onConfirm={async () => {
            try {
              await workspace.deleteReply(deleting);
            } catch (e) {
              setError(e.message);
              setDeleting(null);
              return;
            }
            setDeleting(null);
            if (parent?.id === deleting) setParent(null);
            setFeedback(`Đã xóa ${noun}.`);
          }}
        />
      )}
    </section>
  );
}
