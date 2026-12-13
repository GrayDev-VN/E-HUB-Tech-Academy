import { MessageCircle } from "lucide-react";
import { getForumTags, getForumTopics } from "@/services/forumService.js";
import { forumPostUrl } from "@/lib/routes.js";
import { timeLabel } from "@/lib/dateTime.js";
const forumTags = getForumTags();
const forumTopics = getForumTopics();

export default function ForumPostCard({ post, replyCount, onTag, live }) {
  const excerpt = post.content
    .replace(/```[\s\S]*?```/g, "")
    .replace(/[#*>`]/g, "")
    .replace(/\s+/g, " ")
    .slice(0, 230);
  return (
    <article className="workspace-panel forum-post-card">
      <div className="workspace-author">
        <span>{post.author.initials}</span>
        <div>
          <strong>{post.author.name}</strong>
          <small>
            {timeLabel(post.createdAt)} ·{" "}
            {post.topic?.name || forumTopics.find((t) => t.id === post.topicId)?.name}
          </small>
        </div>
        {!live && <span className="workspace-sample-tag">Mẫu</span>}
      </div>
      <h2>
        <a href={forumPostUrl(post.id)}>{post.title}</a>
      </h2>
      <p className="forum-post-excerpt">
        {excerpt}
        {post.content.length > 230 ? "…" : ""}
      </p>
      <div className="forum-tags">
        {post.tagIds.map((id) => (
          <button key={id} type="button" onClick={() => onTag(id)}>
            #
            {post.tags?.find((t) => t.id === id)?.name ||
              forumTags.find((t) => t.id === id)?.name ||
              id}
          </button>
        ))}
      </div>
      <div className="forum-post-bottom">
        <span>
          <MessageCircle size={15} />
          {live ? "Thảo luận" : `${replyCount} phản hồi mẫu`}
        </span>
        <a href={forumPostUrl(post.id)}>Đọc thảo luận →</a>
      </div>
    </article>
  );
}
