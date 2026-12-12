import "./CourseCard.css";
import { BadgeCheck, BookOpen, Clock3 } from "lucide-react";
import { courseDetailUrl } from "@/lib/routes.js";
import CourseArtwork from "./CourseArtwork.jsx";
import { formatCoursePrice } from "@/lib/format.js";

export default function CourseCard({ course, revealIndex = 0 }) {
  return (
    <article className="home-course-card" data-reveal="" data-reveal-delay={revealIndex % 4}>
      <div className="home-course-image">
        <CourseArtwork variant={course.artwork} />
        <span className={`home-course-badge home-course-badge--${course.category}`}>
          {course.badge}
        </span>
      </div>
      <div className="home-course-body">
        <p className="home-course-meta">
          <Clock3 size={14} aria-hidden="true" />
          {course.duration}
          <span>•</span>
          <BookOpen size={14} aria-hidden="true" />
          {course.highlights}
        </p>
        <h3>
          <a className="home-course-title" href={courseDetailUrl(course.id)}>
            {course.title}
          </a>
        </h3>
        <p className="home-course-description">{course.description}</p>
        <p className="home-course-audience">
          <BadgeCheck size={15} aria-hidden="true" />
          {course.audience}
        </p>
        <div className="home-course-bottom">
          <div>
            {course.originalPrice > course.price && (
              <del>{formatCoursePrice(course.originalPrice)}</del>
            )}
            <strong>{formatCoursePrice(course.price)}</strong>
          </div>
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
