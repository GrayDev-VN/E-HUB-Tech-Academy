import { useEffect, useMemo, useState } from "react";
import { ArrowLeft, MessageCircle, Pencil, Share2, Trash2 } from "lucide-react";
import ForumShell from "../components/ForumShell.jsx";
import ArticleContents from "../components/ArticleContents.jsx";
import { forumArticle } from "../utils/article.js";
import "../styles/ForumArticle.css";
import SafeMarkdown from "@/components/editor/SafeMarkdown.jsx";
import DiscussionThread from "@/components/discussion/DiscussionThread.jsx";
import ConfirmActionDialog from "@/components/ui/ConfirmActionDialog.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import Toast from "@/components/ui/Toast.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import { getCourseById } from "@/services/courseService.js";
import { forumPostUrl } from "@/lib/routes.js";
import { forumUrl } from "../utils/filters.js";
import { timeLabel } from "@/lib/dateTime.js";

export default function ForumDetailPage({ workspace, postId, onNavigate, onOpenAuth, session }) {
  const forumTags = workspace.tags;
  const forumTopics = workspace.topics;
  const post = workspace.posts.find((p) => p.id === postId);
  const { sections, blocks } = useMemo(() => forumArticle(post?.content || ""), [post?.content]);
  const [deleting, setDeleting] = useState(false);
  const [replyError, setReplyError] = useState("");
  const loadReplies = workspace.loadReplies;
  useEffect(() => {
    loadReplies(postId).catch((error) => setReplyError(error.message));
  }, [postId, loadReplies]);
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
        message: "Đã sao chép liên kết diễn đàn.",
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
    <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
      <nav className="workspace-breadcrumb">
        <a href="/forum">
          <ArrowLeft size={13} />
          Diễn đàn tri thức
        </a>
        <span>/</span>
        <span>{forumTopics.find((t) => t.id === post?.topicId)?.name || "Chi tiết thảo luận"}</span>
      </nav>
      {!post ? (
        <div className="workspace-empty">
          <MessageCircle size={35} />
          <h1>Chưa tìm thấy thảo luận này.</h1>
          <p>Nội dung có thể đã bị xóa hoặc không còn tồn tại.</p>
          <a className="home-button home-button-primary" href="/forum">
            Về diễn đàn
          </a>
        </div>
      ) : (
        <>
          <article className="forum-article" id="article-start" tabIndex={-1}>
            <header className="article-heading">
              <h1>{post.title}</h1>
              <div className="workspace-author">
                <span>
                  {post.author.avatarUrl ? (
                    <img src={post.author.avatarUrl} alt="" />
                  ) : (
                    post.author.initials
                  )}
                </span>
                <div>
                  <strong>{post.author.name}</strong>
                  <small>
                    {timeLabel(post.createdAt)}
                    {post.updatedAt && Date.parse(post.updatedAt) > Date.parse(post.createdAt)
                      ? " · đã chỉnh sửa"
                      : ""}
                    {" · "}
                    {workspace.posts.filter((p) => p.author.id === post.author.id).length} bài viết
                  </small>
                </div>
                <div className="workspace-inline-actions">
                  <button type="button" onClick={share}>
                    <Share2 size={15} /> Chia sẻ
                  </button>
                  {post.author.id === workspace.currentUser?.id && (
                    <>
                      <a href={forumPostUrl(post.id) + "/edit"}>
                        <Pencil size={14} /> Sửa
                      </a>
                      <button type="button" onClick={() => setDeleting(true)}>
                        <Trash2 size={14} /> Xóa
                      </button>
                    </>
                  )}
                </div>
              </div>
              {post.tagIds.length > 0 && (
                <div className="forum-tags">
                  {post.tagIds.map((id) => (
                    <a key={id} href={forumUrl({ tagId: id })}>
                      #{forumTags.find((t) => t.id === id)?.name || id}
                    </a>
                  ))}
                </div>
              )}
            </header>
            {sections.length > 0 && <ArticleContents sections={sections} />}
            <SafeMarkdown blocks={blocks} />
          </article>
          <div className="forum-discussion">
            {replyError && <p role="alert">{replyError}</p>}
            <DiscussionThread
              workspace={workspace}
              scope="forum"
              targetId={post.id}
              onOpenAuth={onOpenAuth}
            />
            {related.length > 0 && (
              <section className="article-related">
                <h2>Thảo luận liên quan</h2>
                <ul>
                  {related.map((p) => (
                    <li key={p.id}>
                      <a href={forumPostUrl(p.id)}>{p.title}</a>
                      <small>{p.replyCount} phản hồi</small>
                    </li>
                  ))}
                </ul>
              </section>
            )}
            {course && (
              <div className="forum-course">
                <CourseCard course={course} />
              </div>
            )}
          </div>
        </>
      )}
      {deleting && (
        <ConfirmActionDialog
          title="Xóa câu hỏi của bạn?"
          description="Câu hỏi sẽ được ẩn khỏi diễn đàn."
          onClose={() => setDeleting(false)}
          onConfirm={async () => {
            try {
              await workspace.deletePost(post.id);
              onNavigate("/forum");
            } catch (error) {
              setReplyError(error.message);
              setDeleting(false);
            }
          }}
        />
      )}
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={dismiss} />
      )}
    </ForumShell>
  );
}
