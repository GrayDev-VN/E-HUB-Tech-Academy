import { useState } from "react";
import {
  ArrowRight,
  BadgeCheck,
  BookOpen,
  Check,
  FileText,
  LockKeyhole,
  ReceiptText,
  ShieldCheck,
  Tag,
} from "lucide-react";
import CourseArtwork from "@/components/course/CourseArtwork.jsx";
import { formatCoursePrice } from "@/lib/format.js";
import { courseDetailUrl } from "@/lib/routes.js";
import { getCourseVideos } from "@/services/courseService.js";

export default function CheckoutSummary({ course, onSignIn, onCheck }) {
  const saving = Math.max(0, (course.originalPrice ?? course.price) - course.price);
  const [voucher, setVoucher] = useState("");
  const [voucherFeedback, setVoucherFeedback] = useState(null);
  function applyVoucher(event) {
    event.preventDefault();
    const code = voucher.trim().toUpperCase();
    if (!code) {
      setVoucherFeedback({ error: true, message: "Bạn nhập mã ưu đãi trước nhé." });
      return;
    }
    if (code !== "DEV2025") {
      setVoucherFeedback({ error: true, message: "Bản xem trước chỉ hỗ trợ mã mẫu DEV2025." });
      return;
    }
    setVoucher(code);
    setVoucherFeedback({
      error: false,
      message: "Đã áp dụng mã mẫu DEV2025. Mức giảm minh họa: 0đ.",
    });
  }
  return (
    <aside className="checkout-summary" aria-labelledby="checkout-summary-title">
      <div className="checkout-summary-heading">
        <h2 id="checkout-summary-title">Tóm tắt đơn hàng</h2>
        <span>#DEMO</span>
      </div>
      <div className="checkout-course">
        <div className="checkout-course-art">
          <CourseArtwork variant={course.artwork} />
        </div>
        <div>
          <span className="checkout-course-category">HỌC TRÌNH CHUYÊN SÂU</span>
          <h3>
            <a href={courseDetailUrl(course.id)}>{course.title}</a>
          </h3>
          <div className="checkout-course-tags">
            <span>
              <BookOpen size={11} aria-hidden="true" />
              {course.duration}
            </span>
            <span>{getCourseVideos(course.id).length} video mẫu</span>
          </div>
        </div>
      </div>
      <form className="checkout-voucher" onSubmit={applyVoucher}>
        <label htmlFor="checkout-voucher-code">Mã ưu đãi / Voucher học bổng</label>
        <div className="checkout-voucher-controls">
          <div>
            <Tag size={16} aria-hidden="true" />
            <input
              id="checkout-voucher-code"
              value={voucher}
              onChange={(event) => {
                setVoucher(event.target.value);
                setVoucherFeedback(null);
              }}
              placeholder="Nhập mã ưu đãi"
              maxLength={40}
              aria-invalid={!!voucherFeedback?.error}
              aria-describedby="checkout-voucher-feedback"
            />
          </div>
          <button type="submit" className="home-button home-button-secondary">
            Áp dụng
          </button>
        </div>
        <p
          id="checkout-voucher-feedback"
          className={`checkout-voucher-feedback${voucherFeedback?.error ? " is-error" : ""}`}
          role="status"
        >
          {voucherFeedback ? (
            <>
              {!voucherFeedback.error && <Check size={13} aria-hidden="true" />}
              {voucherFeedback.message}
            </>
          ) : (
            "Dùng mã DEV2025 để thử giao diện áp dụng ưu đãi."
          )}
        </p>
      </form>
      <dl className="checkout-price-lines">
        <div>
          <dt>Giá niêm yết</dt>
          <dd>
            <del>{formatCoursePrice(saving ? course.originalPrice : course.price)}</del>
          </dd>
        </div>
        <div className="checkout-savings">
          <dt>
            <Tag size={14} aria-hidden="true" />
            Ưu đãi học phí trực tiếp
          </dt>
          <dd>−{formatCoursePrice(saving)}</dd>
        </div>
        <div>
          <dt>Mã giảm giá{voucherFeedback && !voucherFeedback.error ? " DEV2025" : ""}</dt>
          <dd>−{formatCoursePrice(0)}</dd>
        </div>
        <div>
          <dt>Thuế giá trị gia tăng (VAT)</dt>
          <dd className="checkout-tax-note">Theo đơn hàng thực tế</dd>
        </div>
        <div className="checkout-total">
          <dt>
            Tổng thanh toán<small>Thanh toán một lần duy nhất</small>
          </dt>
          <dd>
            {formatCoursePrice(course.price)}
            {saving > 0 && (
              <small>
                Tiết kiệm {Math.round((saving / course.originalPrice) * 100)}% · giá minh họa
              </small>
            )}
          </dd>
        </div>
      </dl>
      <button
        className="home-button home-button-primary checkout-confirm-button"
        type="button"
        onClick={onCheck}
      >
        Tôi đã chuyển khoản thành công
        <ArrowRight size={17} aria-hidden="true" />
      </button>
      <p className="checkout-login-caption">
        Nhấn để kiểm tra trạng thái giao dịch. Quyền học chỉ được cấp sau khi hệ thống xác nhận.
      </p>
      {onSignIn && <button className="home-text-button checkout-summary-signin" type="button" onClick={onSignIn}>
        <LockKeyhole size={13} aria-hidden="true" />
        Đăng nhập để thanh toán thật
      </button>}
      <ul className="checkout-assurances">
        <li>
          <ShieldCheck size={17} aria-hidden="true" />
          <span>Kết quả thanh toán được hệ thống xác minh.</span>
        </li>
        <li>
          <BadgeCheck size={17} aria-hidden="true" />
          <span>Quyền học gắn với tài khoản đã đăng ký.</span>
        </li>
        <li>
          <ReceiptText size={17} aria-hidden="true" />
          <span>Giá, ưu đãi và thuế do đơn hàng thực tế quyết định.</span>
        </li>
      </ul>
      <p className="checkout-summary-note">
        <FileText size={14} aria-hidden="true" />
        Đơn hàng, mã ưu đãi và học phí đang là dữ liệu minh họa.
      </p>
    </aside>
  );
}
