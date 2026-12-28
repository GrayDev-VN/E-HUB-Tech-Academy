import "./CourseCard.css";
import CoursePreview from "./CoursePreview.jsx";
import { BookOpen } from "lucide-react";
import { courseDetailUrl } from "@/lib/routes.js";
import CourseArtwork from "./CourseArtwork.jsx";
import CourseCover from "./CourseCover.jsx";
import { formatCoursePrice } from "@/lib/format.js";

export default function CourseCard({ course, revealIndex = 0, catalog = false }) {
  const badge = course.badge || (course.type === "FREE" ? "Miễn phí" : "Trả phí");
  const artwork = course.artwork || "microservices";
  const categoryLabel = course.categoryName || course.category || "Khóa học công nghệ";

  if (catalog) {
    return (
      <article className="catalog-design-card">
        <a className="catalog-design-link" href={courseDetailUrl(course.id)}>
          <CourseCover course={course} />
          <div className="catalog-design-card-info">
            <p>
              <BookOpen size={14} aria-hidden="true" />
              {categoryLabel}
            </p>
            <h3>{course.title}</h3>
            <span className="catalog-summary">{course.description}</span>
          </div>
        </a>
        <div className="catalog-design-card-bottom">
          <strong data-type={course.type}>{formatCoursePrice(course.price)}</strong>
          <CoursePreview course={course} />
        </div>
      </article>
    );
  }

  return (
    <article className="home-course-card" data-reveal="" data-reveal-delay={revealIndex % 4}>
      <div className="home-course-image">
        {course.coverUrl ? <CourseCover course={course} /> : <CourseArtwork variant={artwork} />}
        <span className="home-course-badge">{badge}</span>
      </div>
      <div className="home-course-body">
        <p className="home-course-meta">
          <BookOpen size={14} aria-hidden="true" />
          {categoryLabel}
        </p>
        <h3>
          <a className="home-course-title" href={courseDetailUrl(course.id)}>
            {course.title}
          </a>
        </h3>
        <p className="home-course-description">{course.description}</p>
        <div className="home-course-bottom">
          <div>
            {course.originalPrice > course.price && (
              <del>{formatCoursePrice(course.originalPrice)}</del>
            )}
            <strong>{formatCoursePrice(course.price)}</strong>
          </div>
          <CoursePreview course={course} />
          <a
            className="home-button home-button-secondary"
            aria-label={`Xem chi tiết ${course.title}`}
            href={courseDetailUrl(course.id)}
          >
            Chi tiết
          </a>
        </div>
      </div>
    </article>
  );
}
