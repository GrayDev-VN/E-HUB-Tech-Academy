import { useRef, useState } from "react";
import { MessageCircle, Pencil, Reply, Send, Trash2, X } from "lucide-react";
import MarkdownEditor from "@/components/editor/MarkdownEditor.jsx";
import SafeMarkdown from "@/components/editor/SafeMarkdown.jsx";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { timeLabel, isEdited } from "@/lib/dateTime.js";
import useCourseComments from "./useCourseComments.js";
import { validateContent } from "@/lib/validation.js";
export default function DiscussionThread({ workspace, scope, targetId }) {
  const isCourse = scope === "course";
  const remote = isCourse && /^[0-9a-f]{8}-[0-9a-f-]{27}$/i.test(targetId);
  const api = useCourseComments(targetId, remote);
  workspace = remote ? api : workspace;
  const live = remote || !!workspace.live;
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
  const editor = useRef(null);
  const roots = replies.filter((r) => !r.parentId);
  const safePage = Math.min(page, Math.max(0, Math.ceil(roots.length / 5) - 1));
  async function submit(event) {
    event.preventDefault();
    const text = isCourse ? content.trim() : content;
    const message = validateContent(text, maxLength);
    setError(message);
    if (message) {
      editor.current?.focus();
      return;
    }
    try {
      await workspace.addReply(scope, targetId, text, parent?.id);
    } catch (e) {
      setError(e.message);
      return;
    }
    setContent("");
    setParent(null);
    setFeedback(live ? "Đã thêm phản hồi." : "Đã thêm phản hồi mẫu trong phiên này.");
    setPage(parent ? safePage : Math.floor(roots.length / 5));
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
    setFeedback(live ? "Đã cập nhật phản hồi." : "Đã cập nhật phản hồi mẫu.");
  }
  function renderReply(reply, nested = false) {
    return (
      <article key={reply.id} className={`workspace-reply${nested ? " is-nested" : ""}`}>
        <div className="workspace-author">
          <span>{reply.author.initials}</span>
          <div>
            <strong>{reply.author.name}</strong>
            <small>
              {timeLabel(reply.createdAt)}
              {isEdited(reply.createdAt, reply.updatedAt) ? " · đã chỉnh sửa" : ""}
            </small>
          </div>
          {reply.author.id === workspace.currentUser.id && (
            <div className="workspace-inline-actions">
              <button
                type="button"
                aria-label="Sửa phản hồi của bạn"
                onClick={() => {
                  setEditing(reply.id);
                  setEditContent(reply.content);
                  setEditError("");
                }}
              >
                <Pencil size={14} />
              </button>
              <button
                type="button"
                aria-label="Xóa phản hồi của bạn"
                onClick={() => setDeleting(reply.id)}
              >
                <Trash2 size={14} />
              </button>
            </div>
          )}
        </div>
        {editing === reply.id ? (
          <form onSubmit={(e) => edit(e, reply.id)}>
            <MarkdownEditor
              label="Sửa phản hồi"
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
                Lưu phản hồi
              </button>
            </div>
          </form>
        ) : (
          <SafeMarkdown content={reply.content} />
        )}
        <button
          className="home-text-button workspace-reply-action"
          type="button"
          onClick={() => {
            setParent(replies.find((r) => r.id === reply.parentId) || reply);
            requestAnimationFrame(() => editor.current?.focus());
          }}
        >
          <Reply size={14} />
          Trả lời
        </button>
        {!nested && replies.filter((r) => r.parentId === reply.id).map((r) => renderReply(r, true))}
      </article>
    );
  }
  return (
    <section className="workspace-thread" aria-label="Phản hồi và thảo luận">
      <div className="workspace-section-heading">
        <h2>
          <MessageCircle size={21} />
          Trao đổi &amp; phản hồi <span>{replies.length}</span>
        </h2>
        <small>{remote ? "Bình luận khóa học" : live ? "Diễn đàn" : "Dữ liệu mẫu"}</small>
      </div>
      {roots.length ? (
        roots.slice(safePage * 5, safePage * 5 + 5).map((r) => renderReply(r))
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
      <form className="workspace-panel workspace-reply-form" onSubmit={submit}>
        <h3>Đóng góp câu trả lời hoặc thảo luận</h3>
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
        <MarkdownEditor
          key={parent?.id || "root"}
          textareaRef={editor}
          value={content}
          onChange={(v) => {
            setContent(v);
            setError("");
          }}
          error={error}
          label="Nội dung phản hồi"
          maxLength={maxLength}
          trimForLength={isCourse}
          minRows={6}
        />
        <div className="workspace-form-actions">
          <span>
            {remote
              ? "Bình luận khóa học."
              : live
                ? "Phản hồi trong diễn đàn."
                : "Đăng dưới tài khoản mẫu của bạn."}
          </span>
          <button className="home-button home-button-primary" type="submit">
            <Send size={15} />
            {live ? "Gửi phản hồi" : "Gửi phản hồi mẫu"}
          </button>
        </div>
        <p role="status" className="workspace-feedback">
          {api.error || feedback}
        </p>
      </form>
      {deleting && (
        <ConfirmActionDialog
          title="Xóa phản hồi này?"
          confirmLabel={live ? "Xóa phản hồi" : undefined}
          description={
            live
              ? "Phản hồi và nhánh trả lời sẽ được ẩn."
              : "Phản hồi con của nội dung này cũng sẽ bị xóa trong dữ liệu mẫu."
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
            setFeedback(live ? "Đã xóa phản hồi." : "Đã xóa phản hồi mẫu.");
          }}
        />
      )}
    </section>
  );
}
