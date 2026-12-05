import { Check, FileText } from "lucide-react";

export default function CourseOverview({ course, presentation }) {
  return (
    <>
      <section
        className="course-section course-outcomes"
        id="course-outcomes"
        aria-labelledby="course-outcomes-title"
        data-reveal=""
      >
        <span className="home-eyebrow">HỌC CÓ ĐỊNH HƯỚNG</span>
        <h2 id="course-outcomes-title">Bạn sẽ hiểu được những gì?</h2>
        <p className="course-section-description">
          Những kiến thức bạn có thể tập trung khi theo dõi nội dung khóa học.
        </p>
        <ul className="course-outcome-grid">
          {presentation.outcomes.map((outcome) => (
            <li key={outcome}>
              <span className="course-check">
                <Check size={15} aria-hidden="true" />
              </span>
              <span>{outcome}</span>
            </li>
          ))}
        </ul>
      </section>
      <section
        className="course-section course-syllabus"
        id="course-syllabus"
        aria-labelledby="course-syllabus-title"
        data-reveal=""
      >
        <div className="course-section-heading">
          <div>
            <span className="home-eyebrow">NỘI DUNG HỌC TẬP</span>
            <h2 id="course-syllabus-title">Đề cương khóa học</h2>
          </div>
          <span className="course-format">
            <FileText size={14} aria-hidden="true" />
            Đề cương văn bản
          </span>
        </div>
        <p className="course-section-description">
          Các nội dung chính được trình bày trong các video của khóa học.
        </p>
        <div className="course-syllabus-text">
          {course.syllabus.map((topic, index) => (
            <div key={topic}>
              <h3>{topic}</h3>
              {presentation.syllabusNotes[index] && <p>{presentation.syllabusNotes[index]}</p>}
            </div>
          ))}
        </div>
      </section>
      <section
        className="course-section course-requirements"
        id="course-requirements"
        aria-labelledby="course-requirements-title"
        data-reveal=""
      >
        <span className="home-eyebrow">CHUẨN BỊ ĐỂ BẮT ĐẦU</span>
        <h2 id="course-requirements-title">Khóa học này phù hợp với bạn?</h2>
        <p className="course-audience-copy">
          Dành cho <strong>{course.audience}</strong>.
        </p>
        <ul>
          {presentation.requirements.map((requirement) => (
            <li key={requirement}>
              <Check size={16} aria-hidden="true" />
              <span>{requirement}</span>
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
