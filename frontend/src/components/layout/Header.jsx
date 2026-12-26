import AccountAvatar from "@/components/layout/AccountAvatar.jsx";
import "./Header.css";
import EHubLogoMark from "./EHubLogoMark.jsx";
import { useEffect, useId, useRef, useState } from "react";
import { Menu, Search, X } from "lucide-react";

export default function Header({
  onOpenAuth,
  session,
  query,
  onQueryChange,
  onSearch,
  isCatalog = false,
  isDetail = false,
  isForum = false,
  searchPlaceholder,
  searchLabel,
}) {
  const [logoutError, setLogoutError] = useState("");
  const [scrolled, setScrolled] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const menuId = useId();
  const menuButton = useRef(null);

  useEffect(() => {
    const update = () => setScrolled(window.scrollY > 24);
    update();
    window.addEventListener("scroll", update, { passive: true });
    return () => window.removeEventListener("scroll", update);
  }, []);

  function openAuth(view) {
    if (menuOpen) menuButton.current?.focus();
    setMenuOpen(false);
    onOpenAuth(view);
  }

  function handleSearch(event) {
    event.preventDefault();
    setMenuOpen(false);
    onSearch();
  }

  return (
    <header
      className={`home-header${scrolled ? " is-scrolled" : ""}`}
      onKeyDown={(event) => {
        if (event.key === "Escape" && menuOpen) {
          setMenuOpen(false);
          menuButton.current?.focus();
        }
      }}
    >
      <div className="home-container home-header-inner">
        <a
          className="home-logo"
          href={isCatalog ? "/" : "#trang-chu"}
          aria-label="E-Hub Tech Academy, về đầu trang"
        >
          <EHubLogoMark />
          <span>
            <strong>E-Hub</strong>
            <small>TECH ACADEMY</small>
          </span>
        </a>
        <button
          className="home-menu-toggle"
          type="button"
          ref={menuButton}
          aria-label={menuOpen ? "Đóng điều hướng" : "Mở điều hướng"}
          aria-expanded={menuOpen}
          aria-controls={menuId}
          onClick={() => setMenuOpen((previous) => !previous)}
        >
          {menuOpen ? <X size={22} /> : <Menu size={22} />}
        </button>
        <nav
          id={menuId}
          className={`home-navigation${menuOpen ? " is-open" : ""}`}
          aria-label="Điều hướng chính"
        >
          <div className="home-nav-links">
            <a
              href="/courses"
              aria-current={isCatalog && !isDetail && !isForum ? "page" : undefined}
              onClick={() => setMenuOpen(false)}
            >
              Khám phá khóa học
            </a>
            <a
              href="/forum"
              aria-current={isForum ? "page" : undefined}
              onClick={() => setMenuOpen(false)}
            >
              Diễn đàn tri thức
            </a>
          </div>
          {onSearch && (
            <form className="home-search" role="search" onSubmit={handleSearch}>
              <input
                type="search"
                aria-label={searchLabel || "Tìm kiếm khóa học"}
                placeholder={searchPlaceholder || "Tìm khóa học, kỹ năng, công nghệ..."}
                value={query}
                onChange={(event) => onQueryChange(event.target.value)}
              />
              <button type="submit" aria-label={searchLabel || "Tìm khóa học"}>
                <Search size={18} aria-hidden="true" />
              </button>
            </form>
          )}
          {!session?.user && (
            <div className="home-nav-actions">
                <button
                  className="home-button home-button-quiet"
                  type="button"
                  onClick={() => openAuth("login")}
                >
                  Đăng nhập
                </button>
                <button
                  className="home-button home-button-primary"
                  type="button"
                  onClick={() => openAuth("register")}
                >
                  Đăng ký
                </button>
            </div>
          )}
        </nav>
        {session?.user && (
          <div className="home-nav-actions home-account-actions">
                {session.user.role === "ADMIN" && (
                  <a className="home-button home-button-primary" href="/admin">
                    Admin
                  </a>
                )}
                <AccountAvatar
                  key={session.user.id}
                  user={session.user}
                  session={session}
                  onOpenAuth={onOpenAuth}
                />
                <button
                  className="home-button home-button-quiet"
                  onClick={() => session.logout().catch((error) => setLogoutError(error.message))}
                >
                  Đăng xuất
                </button>
                {logoutError && <span role="alert">{logoutError}</span>}
          </div>
        )}
      </div>
    </header>
  );
}
