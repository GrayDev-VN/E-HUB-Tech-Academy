import { useState } from "react";
import { ArrowLeft, Check, Send, ShieldCheck } from "lucide-react";
import ForumShell from "../components/ForumShell.jsx";
import MarkdownEditor from "@/components/editor/MarkdownEditor.jsx";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import { forumPostUrl } from "@/lib/routes.js";
import { validatePost } from "../utils/validation.js";

export default function ForumComposePage({ workspace, postId, onNavigate, onOpenAuth, session }) {
  const forumTags = workspace.tags;
  const forumTopics = workspace.topics;
  const existing = workspace.posts.find((p) => p.id === postId);
  const canEdit = !postId || existing?.author.id === workspace.currentUser?.id;
  const initial = existing || { title: "", content: "", topicId: "", tagIds: [] };
  const [values, setValues] = useState(() => ({
    title: initial.title,
    content: initial.content,
    topicId: initial.topicId,
    tagIds: [...initial.tagIds],
  }));
  const [errors, setErrors] = useState({});
  const [cancel, setCancel] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [busy, setBusy] = useState(false);
  const [saveError, setSaveError] = useState("");
  function change(field, value) {
    const next = { ...values, [field]: value };
    setValues(next);
    setErrors((previous) => ({
      ...previous,
      [field]: submitted ? validatePost(next, forumTopics, forumTags)[field] : undefined,
    }));
  }
  async function submit(event) {
    event.preventDefault();
    setSubmitted(true);
    const nextErrors = validatePost(values, forumTopics, forumTags);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length) {
      requestAnimationFrame(() => document.querySelector('[aria-invalid="true"]')?.focus());
      return;
    }
    setBusy(true);
    setSaveError("");
    try {
      const id = await workspace.savePost(values, postId);
      onNavigate(forumPostUrl(id));
    } catch (error) {
      setSaveError(error.message || "Chưa lưu được bài viết.");
    } finally { setBusy(false); }
  }
  const checks = [
    values.title.trim().length >= 10,
    values.content.trim().length >= 30,
    !!values.topicId,
    values.tagIds.length > 0,
  ];
  if (workspace.loading) return <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}><p role="status">Đang tải chủ đề diễn đàn…</p></ForumShell>;
  if (!session.user) return <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}><section className="workspace-empty"><h1>Đăng nhập để viết bài</h1><p>Bạn cần đăng nhập để tạo hoặc chỉnh sửa câu hỏi kỹ thuật.</p><button className="home-button home-button-primary" onClick={() => onOpenAuth("login")}>Đăng nhập</button></section></ForumShell>;
  return (
    <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
      <nav className="workspace-breadcrumb">
        <a href="/forum">
          <ArrowLeft size={13} />
          Diễn đàn tri thức
        </a>
        <span>/</span>
        <span>{postId ? "Chỉnh sửa câu hỏi" : "Đặt câu hỏi mới"}</span>
      </nav>
      {!canEdit ? (
        <div className="workspace-empty">
          <ShieldCheck size={34} />
          <h1>Không thể chỉnh sửa bài viết này.</h1>
          <p>Bạn chỉ có thể chỉnh sửa bài viết do chính tài khoản của mình tạo.</p>
          <a href="/forum" className="home-button home-button-primary">
            Về diễn đàn
          </a>
        </div>
      ) : (
        <>
          <section className="forum-compose-hero">
            <span className="workspace-eyebrow">CHIA SẺ ĐỦ NGỮ CẢNH</span>
            <h1>{postId ? "Chỉnh sửa câu hỏi của bạn" : "Soạn thảo & đặt câu hỏi kỹ thuật"}</h1>
            <p>
              Nêu rõ vấn đề, những cách đã thử và kết quả mong đợi để mọi người cùng tìm hướng giải
              quyết.
            </p>
          </section>
          <div className="forum-compose-layout">
            <form onSubmit={submit} noValidate>
              <section className="workspace-panel">
                <div className="workspace-section-heading">
                  <label htmlFor="post-title">Tiêu đề câu hỏi</label>
                  <small>{values.title.length} / 180</small>
                </div>
                <input
                  id="post-title"
                  value={values.title}
                  onChange={(e) => change("title", e.target.value)}
                  maxLength={180}
                  onBlur={() =>
                    setErrors((p) => ({
                      ...p,
                      title: validatePost(values, forumTopics, forumTags).title,
                    }))
                  }
                  placeholder="Ví dụ: Vì sao consumer Kafka bị rebalance khi xử lý batch lâu?"
                  aria-invalid={!!errors.title}
                  aria-describedby={errors.title ? "post-title-error" : undefined}
                />
                {errors.title && (
                  <p className="workspace-error" id="post-title-error" role="alert">
                    {errors.title}
                  </p>
                )}
                <p className="workspace-field-hint">
                  Tóm tắt lỗi hoặc điều bạn muốn hiểu, từ 10 đến 180 ký tự.
                </p>
              </section>
              <fieldset className="workspace-panel forum-topic-picker">
                <legend>Chuyên mục chính</legend>
                {forumTopics.map((topic) => (
                  <label
                    key={topic.id}
                    className={values.topicId === topic.id ? "is-selected" : ""}
                  >
                    <input
                      type="radio"
                      name="topicId"
                      value={topic.id}
                      checked={values.topicId === topic.id}
                      onChange={() => change("topicId", topic.id)}
                      aria-invalid={!!errors.topicId}
                      aria-describedby={errors.topicId ? "post-topic-error" : undefined}
                    />
                    <span>
                      <strong>{topic.name}</strong>
                      <small>{topic.description}</small>
                    </span>
                  </label>
                ))}
                {errors.topicId && (
                  <p className="workspace-error" id="post-topic-error" role="alert">
                    {errors.topicId}
                  </p>
                )}
              </fieldset>
              <section className="workspace-panel">
                <MarkdownEditor
                  label="Nội dung chi tiết & bối cảnh kỹ thuật"
                  value={values.content}
                  onChange={(v) => change("content", v)}
                  error={errors.content}
                />
              </section>
              <fieldset className="workspace-panel forum-tag-picker">
                <legend>
                  Gắn thẻ công nghệ <small>{values.tagIds.length}/5</small>
                </legend>
                <p>Chọn từ các thẻ có sẵn để người khác dễ tìm thấy câu hỏi.</p>
                <div>
                  {forumTags.map((tag) => (
                    <button
                      key={tag.id}
                      type="button"
                      aria-pressed={values.tagIds.includes(tag.id)}
                      onClick={() => {
                        if (!values.tagIds.includes(tag.id) && values.tagIds.length === 5) {
                          setErrors((p) => ({ ...p, tagIds: "Bạn chọn tối đa 5 thẻ nhé." }));
                          return;
                        }
                        change(
                          "tagIds",
                          values.tagIds.includes(tag.id)
                            ? values.tagIds.filter((id) => id !== tag.id)
                            : [...values.tagIds, tag.id],
                        );
                      }}
                    >
                      #{tag.name}
                      {values.tagIds.includes(tag.id) && <Check size={12} />}
                    </button>
                  ))}
                </div>
                {errors.tagIds && (
                  <p className="workspace-error" role="alert">
                    {errors.tagIds}
                  </p>
                )}
              </fieldset>
              {saveError && <p className="workspace-error" role="alert">{saveError}</p>}
              <div className="workspace-panel workspace-form-actions">
                <button
                  className="home-button home-button-secondary"
                  type="button"
                  onClick={() => setCancel(true)}
                >
                  Hủy bỏ
                </button>
                <span>Bài viết sẽ được lưu vào diễn đàn E-HUB.</span>
                <button type="submit" disabled={busy} className="home-button home-button-primary">
                  <Send size={15} />
                  {busy ? "Đang lưu…" : postId ? "Lưu thay đổi" : "Đăng câu hỏi"}
                </button>
              </div>
            </form>
            <aside className="forum-compose-aside">
              <section className="workspace-panel">
                <h2>Viết rõ để cùng hiểu nhanh hơn</h2>
                <ol>
                  <li>Nêu công nghệ và phiên bản bạn đang dùng.</li>
                  <li>Đưa đoạn code tối thiểu có thể tái hiện vấn đề.</li>
                  <li>Mô tả điều đã thử và kết quả mong đợi.</li>
                </ol>
                <div className="forum-draft-check">
                  <strong>
                    Kiểm tra nội dung <span>{checks.filter(Boolean).length}/4</span>
                  </strong>
                  <progress
                    value={checks.filter(Boolean).length}
                    max={4}
                    aria-label="Số gợi ý đã hoàn thành"
                  />
                  <p>Tiêu đề rõ · nội dung đủ · chuyên mục · thẻ công nghệ.</p>
                </div>
              </section>
              <section className="workspace-panel forum-rules">
                <h2>
                  <ShieldCheck size={18} />
                  Trước khi chia sẻ
                </h2>
                <p>Ẩn mật khẩu, token, khóa API và dữ liệu cá nhân khỏi code hoặc log.</p>
                <p>Chỉ chia sẻ nội dung bạn có quyền sử dụng.</p>
              </section>
            </aside>
          </div>
        </>
      )}
      {cancel && (
        <ConfirmActionDialog
          title="Bỏ nội dung đang soạn?"
          description="Các thay đổi chưa lưu trên biểu mẫu sẽ bị bỏ."
          onClose={() => setCancel(false)}
          onConfirm={() => onNavigate(existing ? forumPostUrl(existing.id) : "/forum")}
        />
      )}
    </ForumShell>
  );
}




