import { useRef, useState } from "react";
import { ArrowLeft, ArrowRight, BookOpen, Search, SearchX, Sparkles } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import CatalogFilters from "../components/CatalogFilters.jsx";
import { getCourses } from "@/services/courseService.js";
import {
  CATALOG_PAGE_SIZE,
  catalogCategories,
  catalogSorts,
  catalogUrl,
  readCatalogFilters,
  selectCatalogCourses,
} from "../utils/catalogCourses.js";
import useScrollReveal from "@/hooks/useScrollReveal.js";
import "../styles/CoursesPage.css";

const catalogDemoCourses = getCourses();

export default function CoursesPage({ search, onNavigate, onOpenAuth }) {
  const filters = readCatalogFilters(search);
  const result = selectCatalogCourses(catalogDemoCourses, filters);
  const rootRef = useScrollReveal();
  const resultsRef = useRef(null);
  const [headerDraft, setHeaderDraft] = useState({ source: filters.q, value: filters.q });
  const headerQuery = headerDraft.source === filters.q ? headerDraft.value : filters.q;

  function update(next, scroll = false) {
    onNavigate(catalogUrl({ ...filters, ...next, page: next.page ?? 0 }), { scroll: false });
    if (scroll)
      resultsRef.current?.scrollIntoView({
        behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth",
        block: "start",
      });
  }
  function reset() {
    onNavigate("/courses", { scroll: false });
  }
  function submitSearch(event) {
    event.preventDefault();
    update({ q: new FormData(event.currentTarget).get("q").trim() });
  }
  return (
    <div className="home-page catalog-page" ref={rootRef}>
      <a className="home-skip-link" href="#catalog-content">
        Đến danh sách khóa học
      </a>
      <Header
        query={headerQuery}
        onQueryChange={(value) => setHeaderDraft({ source: filters.q, value })}
        onSearch={() => update({ q: headerQuery.trim() }, true)}
        onOpenAuth={onOpenAuth}
        isCatalog
      />
      <main className="home-container catalog-main" id="catalog-content" tabIndex={-1}>
        <nav className="catalog-breadcrumb" aria-label="Đường dẫn">
          <a href="/">Trang chủ</a>
          <span aria-hidden="true">/</span>
          <span aria-current="page">Khám phá khóa học</span>
        </nav>
        <section className="catalog-banner" aria-labelledby="catalog-title">
          <div>
            <span className="catalog-eyebrow">
              <Sparkles size={15} />
              HỌC HÔM NAY, TIẾN XA NGÀY MAI
            </span>
            <h1 id="catalog-title">
              Bước tiếp theo của bạn
              <br />
              bắt đầu từ một khóa học.
            </h1>
            <p>
              Khám phá Backend, Cloud và AI. Chọn chủ đề phù hợp, học theo nhịp độ của riêng bạn.
            </p>
            <a className="home-button" href="#catalog-results">
              Khám phá ngay
              <ArrowRight size={17} />
            </a>
          </div>
          <div className="catalog-banner-art" aria-hidden="true">
            <span className="catalog-orbit" />
            <span className="catalog-orbit catalog-orbit-two" />
            <BookOpen size={68} strokeWidth={1.3} />
            <span className="catalog-art-label">LEARN. BUILD. GROW.</span>
          </div>
        </section>
        <section className="catalog-search-panel" aria-label="Tìm kiếm và chọn chủ đề">
          <form className="catalog-search-form" onSubmit={submitSearch}>
            <div className="catalog-search-input">
              <Search size={20} aria-hidden="true" />
              <input
                key={filters.q}
                type="search"
                name="q"
                defaultValue={filters.q}
                aria-label="Tìm kiếm khóa học"
                placeholder="Bạn muốn học gì hôm nay?"
              />
            </div>
            <button className="home-button home-button-primary" type="submit">
              Tìm kiếm
            </button>
          </form>
          <div className="catalog-categories" role="group" aria-label="Chủ đề khóa học">
            {catalogCategories.map((category) => (
              <button
                type="button"
                key={category.id}
                aria-pressed={filters.categoryId === category.id}
                onClick={() => update({ categoryId: category.id })}
              >
                {category.label}
              </button>
            ))}
          </div>
        </section>
        <div className="catalog-layout">
          <CatalogFilters
            key={`${filters.minPrice}:${filters.maxPrice}`}
            filters={filters}
            onChange={update}
            onReset={reset}
          />
          <section
            className="catalog-results"
            id="catalog-results"
            ref={resultsRef}
            aria-labelledby="catalog-results-heading"
          >
            <div className="catalog-results-top">
              <div>
                <h2 id="catalog-results-heading">
                  Khám phá khóa học <span>{result.total}</span>
                </h2>
                <p role="status">
                  {result.total
                    ? `Hiển thị ${result.page * CATALOG_PAGE_SIZE + 1}–${Math.min((result.page + 1) * CATALOG_PAGE_SIZE, result.total)} trong ${result.total} khóa học mẫu`
                    : "Không có khóa học phù hợp"}
                  {filters.q && ` cho “${filters.q}”`}
                </p>
              </div>
              <label className="catalog-sort">
                Sắp xếp
                <select
                  value={filters.sort}
                  onChange={(event) => update({ sort: event.target.value })}
                >
                  {catalogSorts.map((sort) => (
                    <option key={sort.value} value={sort.value}>
                      {sort.label}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <p className="home-preview-label">Nội dung và học phí minh họa cho bản xem trước.</p>
            {result.total ? (
              <div className="catalog-course-grid" key={search}>
                {result.courses.map((course, index) => (
                  <CourseCard key={course.id} course={course} revealIndex={index} />
                ))}
              </div>
            ) : (
              <div className="home-courses-empty">
                <SearchX size={36} aria-hidden="true" />
                <h3>Chưa tìm thấy khóa học phù hợp</h3>
                <p>Thử từ khóa khác hoặc mở rộng khoảng học phí nhé.</p>
                <button className="home-button home-button-primary" type="button" onClick={reset}>
                  Xóa bộ lọc
                </button>
              </div>
            )}
            {result.totalPages > 1 && (
              <nav className="catalog-pagination" aria-label="Phân trang khóa học">
                <button
                  type="button"
                  disabled={result.page === 0}
                  onClick={() => update({ page: result.page - 1 }, true)}
                  aria-label="Trang trước"
                >
                  <ArrowLeft size={17} />
                </button>
                {Array.from({ length: result.totalPages }, (_, page) => (
                  <button
                    key={page}
                    type="button"
                    aria-current={page === result.page ? "page" : undefined}
                    aria-label={`Trang ${page + 1}`}
                    onClick={() => update({ page }, true)}
                  >
                    {page + 1}
                  </button>
                ))}
                <button
                  type="button"
                  disabled={result.page === result.totalPages - 1}
                  onClick={() => update({ page: result.page + 1 }, true)}
                  aria-label="Trang tiếp theo"
                >
                  <ArrowRight size={17} />
                </button>
              </nav>
            )}
          </section>
        </div>
      </main>
      <Footer
        onOpenAuth={onOpenAuth}
        onChooseCategory={(categoryId) => update({ categoryId }, true)}
        isCatalog
      />
    </div>
  );
}
