import {
  Check,
  Clock3,
  Download,
  GraduationCap,
  MessagesSquare,
  NotebookPen,
  Video,
} from "lucide-react";
import CourseArtwork from "@/components/course/CourseArtwork.jsx";
import { courseDetailUrl } from "@/lib/routes.js";
import { formatConfirmationTime } from "../utils/paymentConfirmation.js";
import { getCourseVideos } from "@/services/courseService.js";

export default function ConfirmationEnrollment({ course, receipt, onDownload }) {
  return (
    <section
      className="confirmation-enrollment-card"
      id="confirmation-enrollment"
      aria-labelledby="confirmation-enrollment-title"
    >
      <div className="confirmation-enrollment-header">
        <span className="confirmation-enrollment-heading-icon">
          <GraduationCap size={25} aria-hidden="true" />
        </span>
        <div>
          <span>THẺ XÁC NHẬN GHI DANH</span>
          <h2 id="confirmation-enrollment-title">Chặng đường tiếp theo của bạn</h2>
        </div>
        <span className="confirmation-enrollment-header-status">
          <Check size={12} aria-hidden="true" />
          ACTIVE · MẪU
        </span>
      </div>
      <div className="confirmation-enrollment-body">
        <div className="confirmation-enrolled-course">
          <div className="confirmation-enrolled-art">
            <CourseArtwork variant={course.artwork} />
          </div>
          <div>
            <span className="confirmation-enrolled-badge">{course.badge}</span>
            <h3>{course.title}</h3>
            <p>
              <Video size={13} aria-hidden="true" />
              {getCourseVideos(course.id).length} video mẫu<span aria-hidden="true">·</span>
              {course.duration}
            </p>
          </div>
        </div>
        <dl className="confirmation-enrollment-meta">
          <div>
            <dt>Thời gian kích hoạt mẫu</dt>
            <dd>
              <Clock3 size={14} aria-hidden="true" />
              {formatConfirmationTime(receipt.confirmedAt)}
            </dd>
          </div>
          <div>
            <dt>Mã khóa học</dt>
            <dd>{course.id}</dd>
          </div>
        </dl>
        <h3 className="confirmation-resources-title">SẴN SÀNG CHO TRẢI NGHIỆM HỌC TẬP</h3>
        <ul className="confirmation-resources">
          {[
            {
              icon: Video,
              title: "Khám phá từng video theo nội dung",
              detail: "Danh sách video rõ ràng, dễ chọn phần bạn muốn tìm hiểu.",
            },
            {
              icon: NotebookPen,
              title: "Giữ lại kiến thức theo cách của bạn",
              detail: "Lưu ghi chú cá nhân theo thời điểm khi xem video.",
            },
            {
              icon: MessagesSquare,
              title: "Cùng trao đổi để hiểu sâu hơn",
              detail: "Đọc và chia sẻ câu hỏi trong mục hỏi đáp của khóa học.",
            },
          ].map(({ icon: Icon, title, detail }) => (
            <li key={title}>
              <span>
                <Icon size={18} aria-hidden="true" />
              </span>
              <div>
                <strong>{title}</strong>
                <p>{detail}</p>
              </div>
              <Check size={15} aria-hidden="true" />
            </li>
          ))}
        </ul>
        <div className="confirmation-enrollment-actions">
          <button className="home-button home-button-secondary" type="button" onClick={onDownload}>
            <Download size={15} aria-hidden="true" />
            Tải biên lai mẫu
          </button>
          <a href={`${courseDetailUrl(course.id)}#course-community`}>
            <MessagesSquare size={15} aria-hidden="true" />
            Hỏi đáp khóa học
          </a>
        </div>
        <p className="confirmation-demo-caption">
          Ghi danh và thanh toán đang được mô phỏng. Chưa cấp quyền học thật; nút bắt đầu học mở
          phòng học mẫu.
        </p>
      </div>
    </section>
  );
}
