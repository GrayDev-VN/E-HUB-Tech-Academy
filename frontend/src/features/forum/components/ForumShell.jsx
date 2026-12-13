import { useState } from "react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";
import { forumUrl } from "../utils/filters.js";
import "@/styles/workspace.css";
import "../styles/ForumPage.css";
export default function ForumShell({ children, onNavigate, onOpenAuth, query = "", live = false }) {
  const [draft, setDraft] = useState({ source: query, value: query });
  const value = draft.source === query ? draft.value : query;
  return (
    <div className="home-page workspace-page forum-page">
      <a className="home-skip-link" href="#forum-content">
        Đến nội dung diễn đàn
      </a>
      <Header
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
      <div className="workspace-preview-notice">
        <div className="home-container">
          <span>{live ? "DIỄN ĐÀN" : "DỮ LIỆU MẪU"}</span>
          {live
            ? "Bài viết và phản hồi được lưu trên hệ thống."
            : "Bạn đang dùng tài khoản mẫu để thử giao diện. Thay đổi chỉ giữ trong phiên mở trang."}
        </div>
      </div>
      <main id="forum-content" className="home-container forum-main" tabIndex={-1}>
        {children}
      </main>
      <Footer
        isCatalog
        onOpenAuth={onOpenAuth}
        onChooseCategory={(categoryId) => onNavigate(catalogUrl({ categoryId }))}
      />
    </div>
  );
}
