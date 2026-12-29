import { useState } from "react";
import { ArrowRight, SlidersHorizontal, Plus, SearchX } from "lucide-react";
import ForumShell from "../components/ForumShell.jsx";
import { ForumFilters, ForumGuidelines } from "../components/ForumSidebar.jsx";
import ForumPostCard from "../components/ForumPostCard.jsx";
import { forumUrl, readForumFilters, selectForumPosts } from "../utils/filters.js";

function ForumBanner({ onLogin }) {
  return (
    <section className="forum-hero" aria-labelledby="forum-title">
      <h1 id="forum-title">Diễn đàn tri thức</h1>
      <p>
        {onLogin
          ? "Đăng nhập để đọc bài viết, đặt câu hỏi và thảo luận cùng cộng đồng E-Hub."
          : "Cùng gỡ lỗi, trao đổi cách làm và chia sẻ kinh nghiệm từ những dự án thực tế."}
      </p>
      {onLogin ? (
        <button type="button" className="home-button home-button-primary" onClick={onLogin}>
          Đăng nhập <ArrowRight size={17} aria-hidden="true" />
        </button>
      ) : (
        <a className="home-button home-button-primary" href="/forum/new">
          <Plus size={17} aria-hidden="true" /> Đặt câu hỏi
        </a>
      )}
    </section>
  );
}

export default function ForumPage({ workspace, search, onNavigate, onOpenAuth, session }) {
  const [showFilters, setShowFilters] = useState(false);
  const filters = readForumFilters(search);
  const result = selectForumPosts(workspace.posts, filters);
  function update(next) {
    onNavigate(forumUrl({ ...filters, ...next, page: next.page ?? 0 }), { scroll: false });
  }
  if (!session.checking && !session.user) {
    return (
      <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
        <ForumBanner onLogin={() => onOpenAuth("login")} />
      </ForumShell>
    );
  }
  if (session.checking || workspace.loading)
    return (
      <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
        <p role="status">Đang tải diễn đàn…</p>
      </ForumShell>
    );
  if (workspace.error)
    return (
      <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth}>
        <section className="workspace-empty">
          <h1>Chưa tải được diễn đàn</h1>
          <p role="alert">{workspace.error}</p>
          <button className="home-button home-button-primary" onClick={workspace.retry}>
            Thử lại
          </button>
        </section>
      </ForumShell>
    );
  return (
    <ForumShell session={session} onNavigate={onNavigate} onOpenAuth={onOpenAuth} query={filters.q}>
      <ForumBanner />
      <div className="forum-toolbar">
        <div role="group" aria-label="Thứ tự bài viết">
          <button
            type="button"
            aria-pressed={filters.sort === "newest"}
            onClick={() => update({ sort: "newest" })}
          >
            Mới nhất
          </button>
          <button
            type="button"
            aria-pressed={filters.sort === "oldest"}
            onClick={() => update({ sort: "oldest" })}
          >
            Cũ nhất
          </button>
        </div>
        <button
          type="button"
          className="forum-filter-toggle"
          aria-controls="forum-filters"
          aria-expanded={showFilters}
          onClick={() => setShowFilters(!showFilters)}
        >
          <SlidersHorizontal size={15} aria-hidden="true" /> Bộ lọc
        </button>
        <p role="status">
          {result.total} bài viết{filters.q ? ` cho “${filters.q}”` : ""}
        </p>
        {(filters.q || filters.topicId !== "all" || filters.tagId !== "all") && (
          <button
            type="button"
            className="home-text-button"
            onClick={() => onNavigate("/forum", { scroll: false })}
          >
            Xóa bộ lọc
          </button>
        )}
      </div>
      <div className="forum-layout">
        <ForumFilters
          expanded={showFilters}
          filters={filters}
          posts={workspace.posts}
          topics={workspace.topics}
          tags={workspace.tags}
          onChange={update}
        />
        <section className="forum-feed" aria-label="Danh sách thảo luận">
          {result.posts.length ? (
            result.posts.map((post) => (
              <ForumPostCard
                key={post.id}
                post={post}
                replyCount={post.replyCount}
                onTag={(tagId) => update({ tagId })}
                topics={workspace.topics}
                tags={workspace.tags}
              />
            ))
          ) : (
            <div className="workspace-empty workspace-panel">
              <SearchX size={32} />
              <h2>Chưa tìm thấy thảo luận phù hợp</h2>
              <p>Thử từ khóa khác hoặc xóa bộ lọc nhé.</p>
              <button
                type="button"
                className="home-button home-button-secondary"
                onClick={() => onNavigate("/forum")}
              >
                Xem tất cả
              </button>
            </div>
          )}
          {result.totalPages > 1 && (
            <nav className="workspace-pagination" aria-label="Phân trang diễn đàn">
              <button
                type="button"
                disabled={result.page === 0}
                onClick={() => update({ page: result.page - 1 })}
              >
                Trang trước
              </button>
              <span>
                {result.page + 1} / {result.totalPages}
              </span>
              <button
                type="button"
                disabled={result.page + 1 === result.totalPages}
                onClick={() => update({ page: result.page + 1 })}
              >
                Trang tiếp
                <ArrowRight size={13} />
              </button>
            </nav>
          )}
        </section>
        <ForumGuidelines />
      </div>
    </ForumShell>
  );
}
