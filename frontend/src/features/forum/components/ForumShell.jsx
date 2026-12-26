import { useState } from "react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";
import { forumUrl } from "../utils/filters.js";
import "@/styles/workspace.css";
import "../styles/ForumPage.css";
export default function ForumShell({ children, onNavigate, onOpenAuth, session, query = "" }) {
  const [draft, setDraft] = useState({ source: query, value: query });
  const value = draft.source === query ? draft.value : query;
  return (
    <div className="home-page workspace-page forum-page">
      <a className="home-skip-link" href="#forum-content">
        Đến nội dung diễn đàn
      </a>
      <Header
        session={session}
        isCatalog
        isDetail
        isForum
        query={value}
        onQueryChange={(text) => setDraft({ source: query, value: text })}
        onSearch={() => onNavigate(forumUrl({ q: value.trim() }))}
        onOpenAuth={onOpenAuth}
        searchPlaceholder="Tìm câu hỏi, công nghệ, mã nguồn…"
        searchLabel="Tìm kiếm thảo luận"
      />
      <main id="forum-content" className="home-container forum-main" tabIndex={-1}>
        {children}
      </main>
      <Footer isCatalog onChooseCategory={(categoryId) => onNavigate(catalogUrl({ categoryId }))} />
    </div>
  );
}

