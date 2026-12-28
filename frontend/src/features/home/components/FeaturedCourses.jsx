import { useState } from "react";
import { ArrowRight, SearchX } from "lucide-react";
import CourseCard from "@/components/course/CourseCard.jsx";

export default function FeaturedCourses({
  onBrowse,
  courses,
  categories = [],
  error,
  loading,
  query,
  priceType,
  category,
  onReset,
  onPriceChange,
  onCategoryChange,
}) {
  const [expanded, setExpanded] = useState(false);
  const filtered = Boolean(query || category !== "all" || priceType !== "all");
  const visible = expanded || filtered ? courses : courses.slice(0, 6);
  return (
    <section
      className="home-courses home-container"
      id="khoa-hoc"
      aria-labelledby="courses-heading"
    >
      <div className="home-section-intro" data-reveal="">
        <div>
          <span className="home-eyebrow">THƯ VIỆN KHÓA HỌC</span>
          <h2 id="courses-heading">Chọn khóa học tiếp theo</h2>
        </div>
        <button className="home-text-button" type="button" onClick={onBrowse}>
          Xem tất cả khóa học <ArrowRight size={16} aria-hidden="true" />
        </button>
      </div>
      <div className="home-courses-toolbar">
        <div className="home-course-filters">
          <label>
            Chủ đề
            <select value={category} onChange={(event) => onCategoryChange(event.target.value)}>
              <option value="all">Tất cả chủ đề</option>
              {categories.map(({ slug, name }) => (
                <option key={slug} value={slug}>
                  {name}
                </option>
              ))}
            </select>
          </label>
          <label>
            Học phí
            <select value={priceType} onChange={(event) => onPriceChange(event.target.value)}>
              <option value="all">Tất cả học phí</option>
              <option value="free">Miễn phí</option>
              <option value="paid">Có phí</option>
            </select>
          </label>
        </div>
      </div>
      {filtered && (
        <p className="home-search-summary" role="status">
          {courses.length} khóa học phù hợp{query ? ` với “${query}”` : ""}.
        </p>
      )}
      {error ? (
        <p role="alert">{error}</p>
      ) : loading ? (
        <p role="status">Đang tải khóa học…</p>
      ) : courses.length ? (
        <>
          <div className="home-course-grid">
            {visible.map((course, index) => (
              <CourseCard revealIndex={index} key={course.id} course={course} />
            ))}
          </div>
          {visible.length < courses.length && (
            <button
              type="button"
              className="home-button home-button-secondary home-load-more"
              onClick={() => setExpanded(true)}
            >
              Xem thêm {courses.length - visible.length} khóa học
            </button>
          )}
        </>
      ) : (
        <div className="home-courses-empty" role="status">
          <SearchX size={32} aria-hidden="true" />
          <h3>Chưa tìm thấy khóa học phù hợp</h3>
          <p>Thử từ khóa khác hoặc bỏ bộ lọc để khám phá các khóa học.</p>
          <button className="home-button home-button-secondary" type="button" onClick={onReset}>
            Bỏ bộ lọc
          </button>
        </div>
      )}
    </section>
  );
}
