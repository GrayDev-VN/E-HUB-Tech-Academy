import { SearchX } from "lucide-react";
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
  return (
    <section
      className="home-courses home-container"
      id="khoa-hoc"
      aria-labelledby="courses-heading"
    >
      <div className="home-section-intro" data-reveal="">
        <div>
          <span className="home-eyebrow">CHƯƠNG TRÌNH ĐÀO TẠO TIÊU BIỂU</span>
          <h2 id="courses-heading">Khóa học chuyên sâu, kiến thức thực tế.</h2>
        </div>
        <button className="home-text-button" type="button" onClick={onBrowse}>
          Xem tất cả khóa học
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
      {(query || category !== "all" || priceType !== "all") && (
        <p className="home-search-summary" role="status">
          {courses.length} khóa học phù hợp{query ? ` với “${query}”` : ""}.
        </p>
      )}
      {error ? (
        <p role="alert">{error}</p>
      ) : loading ? (
        <p role="status">Đang tải khóa học…</p>
      ) : courses.length ? (
        <div className="home-course-grid">
          {courses.map((course, index) => (
            <CourseCard revealIndex={index} key={course.id} course={course} />
          ))}
        </div>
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
