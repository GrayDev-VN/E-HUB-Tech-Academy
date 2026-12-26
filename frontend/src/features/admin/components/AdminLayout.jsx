import AccountAvatar from "@/components/layout/AccountAvatar.jsx";
import EHubLogoMark from "@/components/layout/EHubLogoMark.jsx";
import { useEffect, useRef, useState } from "react";
import {
  Users, Tags, ShoppingCart, Undo2, Bell, Settings,
  LayoutDashboard,
  BookOpen,
  FolderTree,
  Film,
  ArrowUpRight,
  Menu,
  X,
  Search,
  PanelLeftClose,
  PanelLeftOpen,
  ChevronRight,
} from "lucide-react";

const navigation = [
  ["dashboard", "Tổng quan", LayoutDashboard, "Không gian quản trị"],
  ["categories", "Danh mục", FolderTree, "Nội dung"],
  ["courses", "Khóa học", BookOpen],
  ["media", "Media khóa học", Film],
  ["taxonomy", "Chủ đề và thẻ", Tags],
  ["users", "Người dùng", Users, "Quản lý"],
  ["orders", "Đơn hàng", ShoppingCart],
  ["refunds", "Hoàn tiền", Undo2],
  ["notifications", "Thông báo", Bell],
  ["settings", "Cài đặt", Settings],
];
export default function AdminLayout({ section, children, user, logout, session }) {
  const [logoutError, setLogoutError] = useState("");
  const [open, setOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);
  const [query, setQuery] = useState("");
  const [mobile, setMobile] = useState(false);
  const sidebar = useRef(null);
  const menuButton = useRef(null);
  const title = navigation.find(([key]) => key === section)?.[1] || "Quản trị";
  const visible = navigation.filter(([, label]) =>
    label
      .toLocaleLowerCase("vi")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/đ/g, "d")
      .includes(
        query
          .toLocaleLowerCase("vi")
          .normalize("NFD")
          .replace(/[\u0300-\u036f]/g, "")
          .replace(/đ/g, "d"),
      ),
  );
  useEffect(() => {
    const media = window.matchMedia("(max-width: 760px)");
    function sync() {
      setMobile(media.matches);
      if (!media.matches) setOpen(false);
    }
    sync();
    media.addEventListener("change", sync);
    return () => media.removeEventListener("change", sync);
  }, []);
  useEffect(() => {
    if (!open) return;
    const returnFocus = menuButton.current;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    sidebar.current.querySelector(".admin-menu-close")?.focus();
    function onKey(event) {
      if (event.key === "Escape") {
        setOpen(false);
        return;
      }
      if (event.key !== "Tab") return;
      const items = [...sidebar.current.querySelectorAll("a[href], button, input")].filter(
        (item) => !item.disabled && item.getClientRects().length,
      );
      const first = items[0];
      const last = items.at(-1);
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last?.focus();
      }
      if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first?.focus();
      }
    }
    document.addEventListener("keydown", onKey);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", onKey);
      returnFocus?.focus();
    };
  }, [open]);
  return (
    <div className={`admin-shell ${collapsed ? "is-collapsed" : ""}`}>
      <a className="admin-skip" href="#admin-main">
        Đến nội dung chính
      </a>
      {open && (
        <button
          className="admin-scrim"
          aria-label="Đóng menu"
          onClick={() => setOpen(false)}
          tabIndex={-1}
        />
      )}
      <aside
        ref={sidebar}
        id="admin-navigation"
        className={`admin-sidebar ${open ? "is-open" : ""}`}
        aria-label="Điều hướng quản trị"
        inert={mobile && !open ? true : undefined}
      >
        <a
          className="admin-brand"
          onClick={() => setOpen(false)}
          href="/admin"
          aria-label="E-Hub Admin, tổng quan"
        >
          <EHubLogoMark className="admin-logo-mark" />
          <div>
            E-Hub <b>ADMIN WORKSPACE</b>
          </div>
        </a>
        <button className="admin-menu-close" onClick={() => setOpen(false)} aria-label="Đóng menu">
          <X size={20} />
        </button>
        <div className="admin-nav-search">
          <Search size={16} />
          <input
            aria-label="Tìm nhanh menu quản trị"
            placeholder="Tìm nhanh menu…"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === "Escape") setQuery("");
            }}
          />
          {query && (
            <button aria-label="Xóa tìm kiếm menu" onClick={() => setQuery("")}>
              <X size={13} />
            </button>
          )}
        </div>
        <nav>
          {visible.map(([key, label, Icon, group]) => (
            <div key={key}>
              {group && <p className="admin-nav-group">{group}</p>}
              <a
                href={`/admin/${key === "dashboard" ? "" : key}`}
                title={label}
                aria-label={label}
                aria-current={section === key ? "page" : undefined}
                onClick={() => setOpen(false)}
              >
                <Icon size={19} />
                <span>{label}</span>
                {section === key && <i />}
              </a>
            </div>
          ))}
          {!visible.length && (
            <p className="admin-nav-empty" role="status">
              Không có mục phù hợp.
            </p>
          )}
        </nav>
        <div className="admin-sidebar-bottom">
          <a href="/" title="Về trang học tập">
            Về trang học tập <ArrowUpRight size={17} />
          </a>
        </div>
      </aside>
      <div className="admin-workspace" inert={open ? true : undefined}>
        <header className="admin-header">
          <div>
            <button
              ref={menuButton}
              className="admin-menu-toggle admin-icon-button"
              aria-label="Mở menu quản trị"
              aria-controls="admin-navigation"
              aria-expanded={open}
              onClick={() => setOpen(true)}
            >
              <Menu size={21} />
            </button>
            <button
              className="admin-collapse-toggle admin-icon-button"
              aria-label={collapsed ? "Mở rộng thanh điều hướng" : "Thu gọn thanh điều hướng"}
              aria-expanded={!collapsed}
              onClick={() => {
                setQuery("");
                setCollapsed(!collapsed);
              }}
            >
              {collapsed ? <PanelLeftOpen size={19} /> : <PanelLeftClose size={19} />}
            </button>
            <span className="admin-breadcrumb">
              Không gian quản trị <ChevronRight size={13} />
              <strong>{title}</strong>
            </span>
          </div>
          <div className="admin-identity">
            <AccountAvatar key={user.id} user={user} session={session} />
            <span>
              <strong>{user.displayName}</strong>
              <small>Quản trị viên</small>
            </span>
            <button onClick={() => logout().catch((error) => setLogoutError(error.message))}>
              Đăng xuất
            </button>
          </div>
        </header>
        <main id="admin-main" className="admin-main">
          {logoutError && <p role="alert">{logoutError}</p>}
          {children}
        </main>
        <footer className="admin-footer">
          <strong>E-Hub Tech Academy</strong>
          <span>Học công nghệ. Xây nền tảng.</span>
        </footer>
      </div>
    </div>
  );
}
