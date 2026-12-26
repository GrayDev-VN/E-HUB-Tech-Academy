import { useCallback, useState } from "react";
import { ArrowLeft, ChevronRight, FlaskConical, GraduationCap, Info } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CheckoutSteps from "../components/CheckoutSteps.jsx";
import CheckoutSummary from "../components/CheckoutSummary.jsx";
import PaymentPreview from "../components/PaymentPreview.jsx";
import Toast from "@/components/ui/Toast.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import usePreviewCountdown from "../hooks/usePreviewCountdown.js";
import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";
import { courseDetailUrl, paymentConfirmationUrl } from "@/lib/routes.js";

import { checkoutPreviewStates } from "../utils/checkoutPreview.js";
import "../styles/CheckoutPage.css";

function CheckoutContent({ course, onSignIn, onPaymentSuccess }) {
  const [status, setStatus] = useState("PENDING");
  const [expiresAt, setExpiresAt] = useState(() => Date.now() + 15 * 60 * 1000);
  const expire = useCallback(() => setStatus("EXPIRED"), []);
  const seconds = usePreviewCountdown(expiresAt, status === "PENDING", expire);
  const { notification, notify, dismiss } = useFeedback();
  function checkPayment() {
    notify({
      type: "info",
      title: "Đang ở chế độ xem trước",
      message:
        "Chưa có giao dịch thật để kiểm tra. Nút xác nhận không tự chuyển trạng thái thành công.",
    });
  }
  function resetPreview() {
    setExpiresAt(Date.now() + 15 * 60 * 1000);
    setStatus("PENDING");
  }
  function simulate(value) {
    if (value === "SUCCESS") onPaymentSuccess();
    else if (value === "PENDING") resetPreview();
    else setStatus(value);
  }
  return (
    <>
      <CheckoutSteps isSuccess={status === "SUCCESS"} />
      <div className="checkout-title-row">
        <div>
          <span className="checkout-eyebrow">HOÀN TẤT LỰA CHỌN CỦA BẠN</span>
          <h1>Thêm một bước, gần hơn mục tiêu.</h1>
          <p>Kiểm tra khóa học và tìm hiểu cách thanh toán trước khi bắt đầu.</p>
        </div>
        <span className="checkout-preview-badge">
          <FlaskConical size={14} aria-hidden="true" />
          Bản xem trước
        </span>
      </div>
      <div className="checkout-layout">
        <div className="checkout-payment-column">
          <PaymentPreview
            course={course}
            status={status}
            seconds={seconds}
            onRetry={resetPreview}
            onCheck={checkPayment}
          />
          <section className="checkout-simulator" aria-labelledby="checkout-simulator-title">
            <div>
              <FlaskConical size={17} aria-hidden="true" />
              <h2 id="checkout-simulator-title">Mô phỏng trạng thái giao diện</h2>
            </div>
            <p>
              Chọn một trạng thái để xem trải nghiệm tương ứng. Không tạo đơn hàng, thanh toán hay
              cấp quyền học.
            </p>
            <div
              className="checkout-state-buttons"
              role="group"
              aria-label="Trạng thái thanh toán mẫu"
            >
              {checkoutPreviewStates.map((state) => (
                <button
                  key={state.value}
                  type="button"
                  aria-pressed={status === state.value}
                  onClick={() => simulate(state.value)}
                >
                  {state.label}
                </button>
              ))}
            </div>
          </section>
        </div>
        <CheckoutSummary course={course} onSignIn={onSignIn} onCheck={checkPayment} />
      </div>
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={dismiss} />
      )}
    </>
  );
}

export default function CheckoutPage({ course, onNavigate, onOpenAuth, session }) {
  const [query, setQuery] = useState("");
  const onSignIn = session?.user ? undefined : () => onOpenAuth("login");
  return (
    <div className="home-page checkout-page">
      <a className="home-skip-link" href="#checkout-content">
        Đến nội dung thanh toán
      </a>
      <Header
        session={session}
        query={query}
        onQueryChange={setQuery}
        onSearch={() => onNavigate(catalogUrl({ q: query.trim() }))}
        onOpenAuth={onOpenAuth}
        isCatalog
        isDetail
      />
      <main className="home-container checkout-main" id="checkout-content" tabIndex={-1}>
        <nav className="checkout-breadcrumb" aria-label="Đường dẫn">
          <a href="/">Trang chủ</a>
          <ChevronRight size={13} aria-hidden="true" />
          <a href="/courses">Khóa học</a>
          {course && (
            <>
              <ChevronRight size={13} aria-hidden="true" />
              <a href={courseDetailUrl(course.id)}>Chi tiết khóa học</a>
            </>
          )}
          <ChevronRight size={13} aria-hidden="true" />
          <span aria-current="page">Thanh toán</span>
        </nav>
        {!course || course.price === 0 ? (
          <section className="checkout-unavailable">
            <span>
              <GraduationCap size={40} aria-hidden="true" />
            </span>
            <h1>
              {course
                ? "Khóa học này hoàn toàn miễn phí."
                : "Chưa tìm thấy khóa học để thanh toán."}
            </h1>
            <p>
              {course
                ? "Bạn có thể đăng ký khóa học bằng tài khoản E-Hub. Không cần tạo đơn hàng hay thực hiện thanh toán."
                : "Quay lại danh sách và chọn khóa học bạn muốn tìm hiểu nhé."}
            </p>
            {course ? (
              <>
                {onSignIn ? (
                  <button
                    className="home-button home-button-primary"
                    type="button"
                    onClick={onSignIn}
                  >
                    Đăng nhập để đăng ký học
                  </button>
                ) : (
                  <a className="home-button home-button-primary" href={courseDetailUrl(course.id)}>
                    Xem khóa học để đăng ký
                  </a>
                )}
                <a className="home-text-button" href={courseDetailUrl(course.id)}>
                  Về chi tiết khóa học
                </a>
              </>
            ) : (
              <a className="home-button home-button-primary" href="/courses">
                <ArrowLeft size={16} aria-hidden="true" />
                Khám phá khóa học
              </a>
            )}
          </section>
        ) : (
          <CheckoutContent
            course={course}
            onSignIn={onSignIn}
            onPaymentSuccess={() => onNavigate(paymentConfirmationUrl(course.id))}
          />
        )}
        <div className="checkout-bottom-note">
          <Info size={15} aria-hidden="true" />
          <span>
            Chỉ thanh toán dựa trên thông tin đơn hàng và cổng thanh toán được hệ thống cung cấp.
          </span>
        </div>
      </main>
      <Footer onChooseCategory={(categoryId) => onNavigate(catalogUrl({ categoryId }))} isCatalog />
    </div>
  );
}
