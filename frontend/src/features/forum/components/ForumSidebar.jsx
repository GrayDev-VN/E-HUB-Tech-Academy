import { BookOpen, Check, Hash, MessagesSquare } from "lucide-react";
import { getForumTags, getForumTopics } from "@/services/forumService.js";
const forumTags = getForumTags();
const forumTopics = getForumTopics();

export function ForumFilters({
  filters,
  posts,
  onChange,
  topics = forumTopics,
  tags = forumTags,
  live,
}) {
  return (
    <aside className="forum-left">
      <section className="workspace-panel">
        <h2>
          <MessagesSquare size={16} />
          Chuyên mục chính
        </h2>
        <div className="forum-topic-list">
          {[{ id: "all", name: "Tất cả bài viết" }, ...topics].map((topic) => (
            <button
              key={topic.id}
              type="button"
              aria-pressed={filters.topicId === topic.id}
              onClick={() => onChange({ topicId: topic.id })}
            >
              <span>{topic.name}</span>
              {!live && (
                <small>
                  {posts.filter((p) => topic.id === "all" || p.topicId === topic.id).length}
                </small>
              )}
            </button>
          ))}
        </div>
      </section>
      <section className="workspace-panel">
        <h2>
          <Hash size={16} />
          Thẻ công nghệ
        </h2>
        <div className="forum-tag-filter">
          {tags.map((tag) => (
            <button
              key={tag.id}
              type="button"
              aria-pressed={filters.tagId === tag.id}
              onClick={() => onChange({ tagId: filters.tagId === tag.id ? "all" : tag.id })}
            >
              #{tag.name}
            </button>
          ))}
        </div>
      </section>
    </aside>
  );
}
export function ForumGuidelines() {
  return (
    <aside className="forum-right">
      <section className="workspace-panel forum-rules">
        <h2>
          <Check size={18} />
          Cùng xây cuộc trao đổi tốt
        </h2>
        <ul>
          <li>Mô tả bối cảnh và công nghệ đang sử dụng.</li>
          <li>Đưa ví dụ tối thiểu và log lỗi dưới dạng văn bản.</li>
          <li>Chia sẻ những cách bạn đã thử và điều mong đợi.</li>
          <li>Tôn trọng các góc nhìn khác nhau.</li>
        </ul>
      </section>
      <section className="workspace-panel forum-tip">
        <BookOpen size={26} />
        <h2>Đặt câu hỏi rõ, học sâu hơn.</h2>
        <p>Một câu hỏi có đủ ngữ cảnh giúp người khác hiểu và cùng bạn tìm hướng giải quyết.</p>
        <a href="/forum/new">Viết câu hỏi đầu tiên →</a>
      </section>
    </aside>
  );
}
