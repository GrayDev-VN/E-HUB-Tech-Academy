import { useState } from "react";
import { ArrowLeft, ArrowRight, ChevronRight, GraduationCap, Headset } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import ConfirmationHero from "../components/ConfirmationHero.jsx";
import ConfirmationEnrollment from "../components/ConfirmationEnrollment.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import { getRelatedCourses } from "@/services/courseService.js";
import PaymentReceipt from "../components/PaymentReceipt.jsx";
import ConfirmationNextSteps from "../components/ConfirmationNextSteps.jsx";
import Toast from "@/components/ui/Toast.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import {
  createConfirmationPreview,
  confirmationReceiptText,
} from "../utils/paymentConfirmation.js";
import { learningUrl, checkoutUrl, courseDetailUrl } from "@/lib/routes.js";

import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";

import "../styles/PaymentConfirmationPage.css";

function ConfirmationContent({ course, onNavigate }) {
  const [receipt] = useState(() => createConfirmationPreview(course, new Date().toISOString()));
  const { notification, notify, dismiss } = useFeedback();
  const relatedCourses = getRelatedCourses(course.id, 2);
  const text = confirmationReceiptText(receipt, course.title);
  async function copyReceipt() {
    try {
      await navigator.clipboard.writeText(text);
      notify({
        type: "info",
        title: "Đã sao chép biên lai mẫu",
        message: "Bạn có thể dán nội dung để xem lại thông tin mô phỏng.",
      });
    } catch {
      notify({
        type: "error",
        title: "Chưa sao chép được",
        message: "Bạn có thể dùng nút tải biên lai mẫu để lưu nội dung.",
      });
    }
  }
  function downloadReceipt() {
    const blob = new Blob(["\uFEFF", text], { type: "text/plain;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `bien-lai-mau-${course.id}.txt`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    notify({
      type: "info",
      title: "Đã chuẩn bị biên lai mẫu",
      message: "Tệp văn bản được tải xuống; đây không phải hóa đơn VAT.",
    });
  }
  return (
    <>
      <ConfirmationHero course={course} onStart={() => onNavigate(learningUrl(course.id))} />
      <div className="confirmation-layout">
        <div className="confirmation-left">
          <ConfirmationEnrollment course={course} receipt={receipt} onDownload={downloadReceipt} />
          <ConfirmationNextSteps course={course} />
        </div>
        <div className="confirmation-right">
          <PaymentReceipt receipt={receipt} onCopy={copyReceipt} />
          <div className="confirmation-support">
            <span>
              <Headset size={21} aria-hidden="true" />
            </span>
            <div>
              <strong>Cần hướng dẫn để bắt đầu?</strong>
              <p>Xem lại nội dung và cách học của khóa này.</p>
            </div>
            <a href={courseDetailUrl(course.id)}>Xem hướng dẫn</a>
          </div>
        </div>
      </div>
      {relatedCourses.length > 0 && (
        <section className="confirmation-discover" aria-labelledby="confirmation-discover-title">
          <div className="confirmation-discover-heading">
            <div>
              <span>TIẾP NỐI KIẾN THỨC</span>
              <h2 id="confirmation-discover-title">Giữ nhịp học. Mở thêm góc nhìn.</h2>
              <p>Thêm những nội dung cùng chủ đề để bạn khám phá khi sẵn sàng.</p>
            </div>
            <a href={catalogUrl({ categoryId: course.category })}>
              Khám phá thêm
              <ArrowRight size={15} aria-hidden="true" />
            </a>
          </div>
          <div className="confirmation-discover-grid">
            {relatedCourses.map((item) => (
              <CourseCard key={item.id} course={item} />
            ))}
          </div>
        </section>
      )}
      <div className="confirmation-back">
        <a href={checkoutUrl(course.id)}>
          <ArrowLeft size={14} aria-hidden="true" />
          Quay lại trang thanh toán mẫu
        </a>
      </div>
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={dismiss} />
      )}
    </>
  );
}
export default function PaymentConfirmationPage({ course, onNavigate, onOpenAuth }) {
  const [query, setQuery] = useState("");
  return (
    <div className="home-page confirmation-page">
      <a className="home-skip-link" href="#confirmation-content">
        Đến nội dung xác nhận thanh toán
      </a>
      <Header
        query={query}
        onQueryChange={setQuery}
        onSearch={() => onNavigate(catalogUrl({ q: query.trim() }))}
        onOpenAuth={onOpenAuth}
        isCatalog
        isDetail
      />
      <main className="home-container confirmation-main" id="confirmation-content" tabIndex={-1}>
        <div className="confirmation-topline">
          <nav aria-label="Đường dẫn">
            <a href="/courses">
              <ArrowLeft size={13} aria-hidden="true" />
              Khám phá khóa học
            </a>
            <ChevronRight size={13} aria-hidden="true" />
            <span aria-current="page">Xác nhận thanh toán</span>
          </nav>
          <span className="confirmation-preview-label">
            <span />
            Thành công · dữ liệu mô phỏng
          </span>
        </div>
        {course && course.price > 0 ? (
          <ConfirmationContent course={course} onNavigate={onNavigate} />
        ) : (
          <section className="confirmation-unavailable">
            <GraduationCap size={42} aria-hidden="true" />
            <h1>
              {course
                ? "Khóa miễn phí không cần thanh toán."
                : "Không tìm thấy thông tin khóa học."}
            </h1>
            <p>Chọn khóa học để xem đúng thông tin đăng ký của bạn.</p>
            <a
              className="home-button home-button-primary"
              href={course ? courseDetailUrl(course.id) : "/courses"}
            >
              Xem khóa học
            </a>
          </section>
        )}
      </main>
      <Footer
        onOpenAuth={onOpenAuth}
        onChooseCategory={(categoryId) => onNavigate(catalogUrl({ categoryId }))}
        isCatalog
      />
    </div>
  );
}
