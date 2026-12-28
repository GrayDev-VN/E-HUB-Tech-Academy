import { useRef, useState } from "react";
import { ArrowLeft, ArrowRight, SearchX, LayoutGrid, List } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import CatalogSpotlight from "../components/CatalogSpotlight.jsx";
import AppliedFilters from "../components/AppliedFilters.jsx";
import CatalogFilters from "../components/CatalogFilters.jsx";
import {
  CATALOG_PAGE_SIZE,
  catalogSorts,
  catalogUrl,
  readCatalogFilters,
  selectCatalogCourses,
} from "../utils/catalogCourses.js";
import useScrollReveal from "@/hooks/useScrollReveal.js";
import "../styles/CoursesPage.css";
import "../styles/LiveCoursePage.css";

export default function CoursesPage({ search, onNavigate, onOpenAuth, catalog = {}, session }) {
  const categories = [
    { id: "all", label: "Tất cả" },
    ...(catalog.categories ?? []).map(({ slug, name }) => ({ id: slug, label: name })),
  ];
  const filters = readCatalogFilters(search, categories);
  const result = selectCatalogCourses(catalog.courses ?? [], filters);
  const [listView, setListView] = useState(false);
  const rootRef = useScrollReveal();
  const resultsRef = useRef(null);
  const [headerDraft, setHeaderDraft] = useState({ source: filters.q, value: filters.q });
  const headerQuery = headerDraft.source === filters.q ? headerDraft.value : filters.q;

  function update(next, scroll = false) {
    onNavigate(catalogUrl({ ...filters, ...next, page: next.page ?? 0 }), { scroll: false });
    if (!scroll) return;
    requestAnimationFrame(() => {
      resultsRef.current?.scrollIntoView({
        behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth",
        block: "start",
      });
    });
  }
  function reset() {
    onNavigate("/courses", { scroll: false });
  }
  return (
    <div className="home-page catalog-page course-catalog-design" ref={rootRef}>
      <a className="home-skip-link" href="#catalog-results">
        Đến danh sách khóa học
      </a>
      <Header
        session={session}
        query={headerQuery}
        onQueryChange={(value) => setHeaderDraft({ source: filters.q, value })}
        onSearch={() => update({ q: headerQuery.trim() }, true)}
        onOpenAuth={onOpenAuth}
        isCatalog
      />
      <main className="home-container catalog-main" id="catalog-content" tabIndex={-1}>
        {catalog.error && <p role="alert">{catalog.error}</p>}
        <nav className="catalog-breadcrumb" aria-label="Đường dẫn">
          <a href="/">Trang chủ</a>
          <span aria-hidden="true">/</span>
          <span aria-current="page">Khóa học</span>
        </nav>
        {catalog.loading ? (
          <div className="catalog-spotlight is-loading" role="status">
            Đang tải khóa học…
          </div>
        ) : (
          <CatalogSpotlight courses={catalog.courses ?? []} />
        )}
        <section ref={resultsRef} className="catalog-shelf" aria-labelledby="catalog-heading">
          <div className="catalog-results-top">
            <h1 id="catalog-heading" className="catalog-design-title">
              Tất cả khóa học
            </h1>
            <div>
              <p role="status">
                {catalog.loading
                  ? "Đang tải danh sách"
                  : catalog.error
                    ? "Chưa tải được danh sách"
                    : result.total
                      ? `Hiển thị ${result.page * CATALOG_PAGE_SIZE + 1}–${Math.min((result.page + 1) * CATALOG_PAGE_SIZE, result.total)} trong ${result.total} khóa học`
                      : "Không có khóa học phù hợp"}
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
            <div className="catalog-view" role="group" aria-label="Cách hiển thị khóa học">
              <button
                type="button"
                aria-label="Dạng lưới"
                title="Dạng lưới"
                aria-pressed={!listView}
                onClick={() => setListView(false)}
              >
                <LayoutGrid size={18} aria-hidden="true" />
              </button>
              <button
                type="button"
                aria-label="Dạng danh sách"
                title="Dạng danh sách"
                aria-pressed={listView}
                onClick={() => setListView(true)}
              >
                <List size={19} aria-hidden="true" />
              </button>
            </div>
          </div>
          {!catalog.loading && !catalog.error && (
            <AppliedFilters filters={filters} categories={categories} onChange={update} />
          )}
          <div className="catalog-layout">
            <CatalogFilters
              key={catalog.loading ? "loading" : search}
              categories={categories}
              filters={filters}
              onChange={(next) => update(next, window.matchMedia("(max-width: 800px)").matches)}
              onReset={reset}
            />
            <section
              className="catalog-results"
              id="catalog-results"
              tabIndex={-1}
              aria-label="Kết quả tìm kiếm"
            >
              {catalog.loading || catalog.error ? null : result.total ? (
                <div
                  className={listView ? "catalog-course-grid is-list" : "catalog-course-grid"}
                  key={search}
                >
                  {result.courses.map((course) => (
                    <CourseCard key={course.id} course={course} catalog />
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
        </section>
      </main>
      <Footer onChooseCategory={(categoryId) => update({ categoryId }, true)} isCatalog />
    </div>
  );
}
