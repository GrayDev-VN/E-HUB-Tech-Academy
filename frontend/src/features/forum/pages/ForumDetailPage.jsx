import { useState } from "react";
import { ArrowLeft, MessageCircle, Pencil, Share2, Trash2 } from "lucide-react";
import ForumShell from "../components/ForumShell.jsx";
import SafeMarkdown from "@/components/editor/SafeMarkdown.jsx";
import DiscussionThread from "@/components/discussion/DiscussionThread.jsx";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import Toast from "@/components/ui/Toast.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import { getForumTags, getForumTopics } from "@/services/forumService.js";
import { getCourseById } from "@/services/courseService.js";
import { forumPostUrl } from "@/lib/routes.js";
import { forumUrl } from "../utils/filters.js";
import { timeLabel, isEdited } from "@/lib/dateTime.js";

export default function ForumDetailPage({ workspace, postId, onNavigate, onOpenAuth }) {
  const forumTags = workspace.tags || getForumTags();
  const forumTopics = workspace.topics || getForumTopics();
  const post = workspace.posts.find((p) => p.id === postId);
  const [deleting, setDeleting] = useState(false);
  const { notification, notify, dismiss } = useFeedback();
  const related = workspace.posts
    .filter(
      (p) =>
        p.id !== postId &&
        (p.topicId === post?.topicId || p.tagIds.some((id) => post?.tagIds.includes(id))),
    )
    .slice(0, 3);
  const course = getCourseById(post?.courseId);
  async function share() {
    try {
      await navigator.clipboard.writeText(`${window.location.origin}${forumPostUrl(post.id)}`);
      notify({
        type: "info",
        title: "Đã sao chép liên kết",
        message: "Liên kết đến bài viết.",
      });
    } catch {
      notify({
        type: "error",
        title: "Chưa sao chép được",
        message: "Bạn có thể sao chép liên kết từ thanh địa chỉ.",
      });
    }
  }
  return (
    <ForumShell live={workspace.live} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
      <nav className="workspace-breadcrumb">
        <a href="/forum">
          <ArrowLeft size={13} />
          Diễn đàn tri thức
        </a>
        <span>/</span>
        <span>Chi tiết thảo luận</span>
      </nav>
      {!post ? (
        <div className="workspace-empty">
          <MessageCircle size={35} />
          <h1>Chưa tìm thấy thảo luận này.</h1>
          <p>Nội dung có thể đã bị xóa hoặc chỉ tồn tại trong một phiên mẫu trước.</p>
          <a className="home-button home-button-primary" href="/forum">
            Về diễn đàn
          </a>
        </div>
      ) : (
        <>
          <header className="forum-detail-hero">
            <div className="forum-detail-top">
              <span className="workspace-sample-tag">
                {workspace.live ? "THẢO LUẬN" : "THẢO LUẬN MẪU"}
              </span>
              <button className="home-text-button" type="button" onClick={share}>
                <Share2 size={14} />
                Chia sẻ
              </button>
            </div>
            <h1>{post.title}</h1>
            <div className="workspace-author">
              <span>{post.author.initials}</span>
              <div>
                <strong>{post.author.name}</strong>
                <small>
                  {timeLabel(post.createdAt)} ·{" "}
                  {forumTopics.find((t) => t.id === post.topicId)?.name}
                  {isEdited(post.createdAt, post.updatedAt) ? " · đã chỉnh sửa" : ""}
                </small>
              </div>
              {post.author.id === workspace.currentUser.id && (
                <div className="workspace-inline-actions">
                  <a href={`${forumPostUrl(post.id)}/edit`}>
                    <Pencil size={14} />
                    Sửa
                  </a>
                  <button type="button" onClick={() => setDeleting(true)}>
                    <Trash2 size={14} />
                    Xóa
                  </button>
                </div>
              )}
            </div>
            <div className="forum-tags">
              {post.tagIds.map((id) => (
                <a key={id} href={forumUrl({ tagId: id })}>
                  #{forumTags.find((t) => t.id === id)?.name || id}
                </a>
              ))}
            </div>
          </header>
          <div className="forum-detail-layout">
            <div className="forum-discussion">
              <article className="workspace-panel forum-question">
                <h2>Mô tả bài toán kỹ thuật</h2>
                <SafeMarkdown content={post.content} />
              </article>
              <DiscussionThread workspace={workspace} scope="forum" targetId={post.id} />
            </div>
            <aside className="forum-detail-aside">
              <section className="workspace-panel">
                <h2>Thông tin tác giả</h2>
                <div className="workspace-author">
                  <span>{post.author.initials}</span>
                  <div>
                    <strong>{post.author.name}</strong>
                    <small>{workspace.live ? "Thành viên" : "Thành viên minh họa"}</small>
                  </div>
                </div>
                <p className="workspace-field-hint">
                  {workspace.live
                    ? "Tác giả bài viết."
                    : `${workspace.posts.filter((p) => p.author.id === post.author.id).length} bài viết trong dữ liệu mẫu.`}
                </p>
              </section>
              <section className="workspace-panel">
                <h2>Thảo luận liên quan</h2>
                {related.length ? (
                  <ul className="forum-related-posts">
                    {related.map((p) => (
                      <li key={p.id}>
                        <a href={forumPostUrl(p.id)}>{p.title}</a>
                        <small>
                          {
                            workspace.replies.filter(
                              (r) => r.scope === "forum" && r.targetId === p.id,
                            ).length
                          }{" "}
                          {workspace.live ? "phản hồi" : "phản hồi mẫu"}
                        </small>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="workspace-muted">Chưa có bài cùng chủ đề.</p>
                )}
              </section>
              {course && (
                <div className="forum-course">
                  <CourseCard course={course} />
                </div>
              )}
              <section className="workspace-panel forum-rules">
                <h2>Thảo luận có cơ sở</h2>
                <p>
                  Đối chiếu câu trả lời với tài liệu và môi trường của bạn trước khi áp dụng. Nội
                  dung{" "}
                  {workspace.live
                    ? "do các thành viên đóng góp."
                    : "ở đây là ví dụ để xem giao diện."}
                </p>
              </section>
            </aside>
          </div>
        </>
      )}
      {deleting && (
        <ConfirmActionDialog
          title="Xóa câu hỏi của bạn?"
          description={
            workspace.live
              ? "Bài viết và các phản hồi sẽ được ẩn."
              : "Câu hỏi và các phản hồi của bài này sẽ được xóa khỏi phiên mẫu."
          }
          confirmLabel={workspace.live ? "Xóa bài viết" : undefined}
          onClose={() => setDeleting(false)}
          onConfirm={async () => {
            try {
              await workspace.deletePost(post.id);
            } catch (e) {
              setDeleting(false);
              notify({ type: "error", title: "Không xóa được", message: e.message });
              return;
            }
            onNavigate("/forum");
          }}
        />
      )}
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={dismiss} />
      )}
    </ForumShell>
  );
}
