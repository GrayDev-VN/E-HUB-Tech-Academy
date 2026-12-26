import {
  BookOpen,
  FileText,
  LockKeyhole,
  MessagesSquare,
  NotebookPen,
  Share2,
  ShieldCheck,
} from "lucide-react";
import { checkoutUrl } from "@/lib/routes.js";
import { formatCoursePrice } from "@/lib/format.js";

const benefits = [
  { icon: BookOpen, text: "Học qua các video theo từng nội dung" },
  { icon: FileText, text: "Tài liệu đính kèm khi được cung cấp" },
  { icon: NotebookPen, text: "Ghi chú cá nhân theo thời điểm video" },
  { icon: MessagesSquare, text: "Trao đổi trong phần hỏi đáp của khóa học" },
];

export default function CourseEnrollmentCard({ course, onStart, onShare, isAdmin, signedIn }) {
  const isFree = course.price === 0;
  const hasDiscount = course.originalPrice > course.price;
  return (
    <aside
      className={`course-enrollment${isFree ? " course-enrollment--free" : ""}`}
      aria-labelledby="course-price-title"
    >
      <div className="course-enrollment-label">
        <span id="course-price-title">
          {isFree ? "BẮT ĐẦU TỪ NỀN TẢNG" : "ĐẦU TƯ CHO KIẾN THỨC"}
        </span>
        <span className="course-price-type">{isFree ? "Miễn phí" : "Có phí"}</span>
      </div>
      <div className="course-price">
        <strong>{formatCoursePrice(course.price)}</strong>
        {hasDiscount && <del>{formatCoursePrice(course.originalPrice)}</del>}
      </div>
      <p className="course-price-caption">
        {isFree ? "Học phí 0đ. Không cần bước thanh toán." : "Học phí minh họa cho khóa học này."}
      </p>
      <button
        className="home-button home-button-primary course-enroll-button"
        type="button"
        onClick={onStart}
      >
        {(isAdmin || (signedIn && isFree)) ? "Vào học ngay" : signedIn ? "Đến trang thanh toán" : isFree ? "Đăng ký học miễn phí" : "Đăng ký học ngay"}
      </button>
      {!isAdmin && !isFree && (
        <a className="course-checkout-preview" href={checkoutUrl(course.id)}>
          Xem trước giao diện thanh toán
        </a>
      )}
      {!signedIn && <p className="course-signin-note">
        <LockKeyhole size={13} aria-hidden="true" />
        Đăng nhập để tiếp tục {isFree ? "đăng ký học" : "đến bước thanh toán"}.
      </p>}
      <a className="course-outline-link" href="#course-syllabus">
        Xem đề cương trước khi đăng ký
      </a>
      <div className="course-benefits">
        <h3>Trải nghiệm học tập</h3>
        <ul>
          {benefits.map(({ icon: Icon, text }) => (
            <li key={text}>
              <Icon size={18} aria-hidden="true" />
              <span>{text}</span>
            </li>
          ))}
        </ul>
      </div>
      <div className="course-access-note">
        <ShieldCheck size={20} aria-hidden="true" />
        <p>
          {isAdmin ? "Bạn có quyền truy cập toàn bộ bài học." : isFree
            ? "Khóa miễn phí cũng cần đăng ký để truy cập nội dung và lưu ghi chú riêng."
            : "Quyền học được cấp sau khi thanh toán được hệ thống xác nhận."}
        </p>
      </div>
      <button className="course-share-button" type="button" onClick={onShare}>
        <Share2 size={15} aria-hidden="true" />
        Sao chép liên kết khóa học
      </button>
      <p className="home-preview-label">
        Bản xem trước giao diện. Chưa phát sinh đăng ký học hay thanh toán thật.
      </p>
    </aside>
  );
}
