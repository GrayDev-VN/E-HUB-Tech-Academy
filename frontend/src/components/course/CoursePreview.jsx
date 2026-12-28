import { useState } from "react";
import { ArrowRight, Eye, ListOrdered } from "lucide-react";
import Dialog from "@/components/ui/Dialog.jsx";
import { courseDetailUrl } from "@/lib/routes.js";
import { formatCoursePrice } from "@/lib/format.js";
import "./CoursePreview.css";

export default function CoursePreview({ course }) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button
        className="course-preview-trigger"
        type="button"
        aria-label={"Xem nhanh " + course.title}
        aria-haspopup="dialog"
        onClick={() => setOpen(true)}
      >
        <Eye size={16} aria-hidden="true" /> Xem nhanh
      </button>
      {open && (
        <Dialog className="course-preview" label={course.title} onClose={() => setOpen(false)}>
          <PreviewContent course={course} />
        </Dialog>
      )}
    </>
  );
}

function PreviewContent({ course }) {
  const topics = (course.syllabusText || "")
    .split(/\r?\n|<br\s*\/?>/i)
    .map((line) => line.trim().replace(/^(?:\d+[.)]|[-•])\s+/, ""))
    .filter(Boolean);
  return (
    <>
      <div className="preview-intro">
        <span>{course.categoryName || "Khóa học E-Hub"}</span>
        <h2 tabIndex={-1}>{course.title}</h2>
      </div>
      <div className="preview-body">
        {course.description && <p>{course.description}</p>}
        <h3>
          <ListOrdered size={20} aria-hidden="true" />
          Đề cương khóa học
        </h3>
        {topics.length ? (
          <ol>
            {topics.map((topic, index) => (
              <li key={index}>{topic}</li>
            ))}
          </ol>
        ) : (
          <p>Đề cương đang được cập nhật.</p>
        )}
      </div>
      <div className="preview-actions">
        <strong>{formatCoursePrice(course.price)}</strong>
        <a href={courseDetailUrl(course.id)}>
          Xem chi tiết <ArrowRight size={16} aria-hidden="true" />
        </a>
      </div>
    </>
  );
}
