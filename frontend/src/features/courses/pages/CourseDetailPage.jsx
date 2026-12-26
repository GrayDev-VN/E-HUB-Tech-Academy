import { useState } from "react";
import {
  ArrowLeft,
  ArrowUpRight,
  BookOpen,
  Check,
  ChevronRight,
  Clock3,
  Compass,
  FileQuestion,
  Globe,
  Video,
} from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CourseArtwork from "@/components/course/CourseArtwork.jsx";
import CourseCard from "@/components/course/CourseCard.jsx";
import CourseEnrollmentCard from "../components/CourseEnrollmentCard.jsx";
import CourseOverview from "../components/CourseOverview.jsx";
import CourseVideos from "../components/CourseVideos.jsx";
import CourseCommunity from "../components/CourseCommunity.jsx";
import Toast from "@/components/ui/Toast.jsx";
import useFeedback from "@/hooks/useFeedback.js";
import useScrollReveal from "@/hooks/useScrollReveal.js";
import { catalogCategories, catalogUrl } from "../utils/catalogCourses.js";
import { courseDetailUrl, checkoutUrl, learningUrl } from "@/lib/routes.js";
import {
  getRelatedCourses,
  getCoursePresentation,
  getCourseVideos,
} from "@/services/courseService.js";

import "../styles/CourseDetailPage.css";

export default function CourseDetailPage({ course, onNavigate, onOpenAuth, session }) {
  const rootRef = useScrollReveal();
  const [query, setQuery] = useState("");
  const { notification, notify, dismiss } = useFeedback();
  const isAdmin = session?.user?.role === "ADMIN";
  const openLesson = (videoId) => onNavigate(learningUrl(course.id, videoId));
  const signedIn = Boolean(session?.user);
  const canLearn = isAdmin || (signedIn && course?.price === 0);
  function startCourse(videoId) {
    if (!signedIn) return onOpenAuth("login");
    if (canLearn) return openLesson(videoId);
    onNavigate(checkoutUrl(course.id));
  }
  const onSignIn = () => onOpenAuth("login");
  const category = catalogCategories.find((item) => item.id === course?.category);
  const videos = course ? getCourseVideos(course.id) : [];
  const presentation = course ? getCoursePresentation(course) : null;
  const relatedCourses = course ? getRelatedCourses(course.id, 3) : [];

  function handleSectionLink(event) {
    if (
      event.defaultPrevented ||
      event.button !== 0 ||
      event.metaKey ||
      event.ctrlKey ||
      event.shiftKey ||
      event.altKey
    )
      return;
    const link = event.target.closest('a[href^="#"]');
    if (!link || link.target || link.hasAttribute("download")) return;
    const target = document.getElementById(link.hash.slice(1));
    if (!target) return;
    event.preventDefault();
    window.history.pushState(window.history.state, "", link.hash);
    target.scrollIntoView({
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth",
      block: "start",
    });
    target.tabIndex = -1;
    target.focus({ preventScroll: true });
  }

  async function shareCourse() {
    try {
      await navigator.clipboard.writeText(`${window.location.origin}${courseDetailUrl(course.id)}`);
      notify({
        type: "info",
        title: "Đã sao chép liên kết",
        message: "Bạn có thể gửi liên kết khóa học cho bạn bè.",
      });
    } catch {
      notify({
        type: "error",
        title: "Chưa sao chép được",
        message: "Bạn có thể sao chép đường dẫn từ thanh địa chỉ trình duyệt.",
      });
    }
  }

  return (
    <div
      className={`home-page course-detail-page${course?.price === 0 ? " course-detail-page--free" : ""}`}
      ref={rootRef}
      onClick={handleSectionLink}
    >
      <a className="home-skip-link" href="#course-detail-content">
        Đến nội dung khóa học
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
      <main className="home-container course-detail-main" id="course-detail-content" tabIndex={-1}>
        <nav className="course-breadcrumb" aria-label="Đường dẫn">
          <a href="/">Trang chủ</a>
          <ChevronRight size={13} aria-hidden="true" />
          <a href="/courses">Khám phá khóa học</a>
          {course && (
            <>
              <ChevronRight size={13} aria-hidden="true" />
              <a href={catalogUrl({ categoryId: course.category })}>{category?.label}</a>
            </>
          )}
          <ChevronRight size={13} aria-hidden="true" />
          <span aria-current="page">{course ? "Chi tiết khóa học" : "Không tìm thấy"}</span>
        </nav>
        {!course ? (
          <section className="course-not-found">
            <FileQuestion size={48} strokeWidth={1.3} aria-hidden="true" />
            <span className="home-eyebrow">KHÓA HỌC KHÔNG TỒN TẠI</span>
            <h1>Chưa tìm thấy khóa học này.</h1>
            <p>Đường dẫn có thể chưa đúng. Bạn thử quay lại danh sách và chọn một khóa học nhé.</p>
            <a className="home-button home-button-primary" href="/courses">
              <ArrowLeft size={17} aria-hidden="true" />
              Khám phá khóa học
            </a>
          </section>
        ) : (
          <>
            <div className="course-detail-layout">
              <div className="course-lead">
                <div className="course-detail-badges">
                  <span>{course.badge}</span>
                  <span className="course-category-badge">{category?.label}</span>
                  {course.price === 0 && (
                    <span className="course-free-badge">
                      <Check size={13} aria-hidden="true" />
                      Học phí 0đ
                    </span>
                  )}
                </div>
                <h1>{course.title}</h1>
                <p className="course-detail-description">{course.description}</p>
                <div className="course-detail-meta">
                  <span>
                    <Video size={16} aria-hidden="true" />
                    {videos.length} video mẫu
                  </span>
                  <span>
                    <Clock3 size={16} aria-hidden="true" />
                    {course.duration}
                  </span>
                  <span>
                    <Globe size={16} aria-hidden="true" />
                    Tiếng Việt
                  </span>
                </div>
                <div className="course-audience-banner">
                  <span>
                    <Compass size={24} aria-hidden="true" />
                  </span>
                  <div>
                    <small>DÀNH CHO HÀNH TRÌNH CỦA BẠN</small>
                    <strong>{course.audience}</strong>
                    <p>Đọc đề cương và nội dung video để chọn điểm bắt đầu phù hợp.</p>
                  </div>
                </div>
                <div className="course-visual">
                  <div className="course-visual-art">
                    <CourseArtwork variant={course.artwork} />
                  </div>
                  <div className="course-visual-overlay">
                    <span className="course-visual-tag">
                      <BookOpen size={14} aria-hidden="true" />
                      KHÁM PHÁ NỘI DUNG
                    </span>
                    <div>
                      <h2>Từ kiến thức đến cách làm.</h2>
                      <p>Xem nội dung từng video trước khi bắt đầu hành trình học của bạn.</p>
                      <a className="home-button" href="#course-videos">
                        Xem danh sách video
                        <ArrowUpRight size={16} aria-hidden="true" />
                      </a>
                    </div>
                    <span className="course-visual-caption">
                      E-HUB TECH ACADEMY<span>Học theo nhịp độ của bạn</span>
                    </span>
                  </div>
                </div>
              </div>
              <CourseEnrollmentCard isAdmin={isAdmin} signedIn={signedIn} onStart={() => startCourse()} course={course} onShare={shareCourse} />
              <div className="course-body">
                <nav className="course-section-nav" aria-label="Nội dung chi tiết">
                  <a href="#course-outcomes">Tổng quan</a>
                  <a href="#course-videos">Video khóa học</a>
                  <a href="#course-syllabus">Đề cương</a>
                  <a href="#course-requirements">Chuẩn bị</a>
                  <a href="#course-community">Đánh giá &amp; hỏi đáp</a>
                </nav>
                <CourseOverview course={course} presentation={presentation} />
                <CourseVideos canLearn={canLearn} signedIn={signedIn} onStart={startCourse} courseId={course.id} videos={videos} />
                <CourseCommunity onSignIn={onSignIn} />
              </div>
            </div>
            {relatedCourses.length > 0 && (
              <section className="course-related" aria-labelledby="course-related-title">
                <div className="course-related-heading">
                  <div>
                    <span className="home-eyebrow">TIẾP TỤC KHÁM PHÁ</span>
                    <h2 id="course-related-title">Cùng chủ đề, thêm góc nhìn.</h2>
                  </div>
                  <a
                    className="home-text-button"
                    href={catalogUrl({ categoryId: course.category })}
                  >
                    Xem tất cả
                    <ArrowUpRight size={16} aria-hidden="true" />
                  </a>
                </div>
                <div className="course-related-grid">
                  {relatedCourses.map((item, index) => (
                    <CourseCard key={item.id} course={item} revealIndex={index} />
                  ))}
                </div>
              </section>
            )}
            <p className="course-demo-note">
              Nội dung, danh sách video và học phí đang là dữ liệu minh họa. Bản xem trước chưa phát
              video, đăng ký học hoặc thanh toán thật.
            </p>
          </>
        )}
      </main>
      <Footer onChooseCategory={(categoryId) => onNavigate(catalogUrl({ categoryId }))} isCatalog />
      {notification && (
        <Toast key={notification.id} notification={notification} onDismiss={dismiss} />
      )}
    </div>
  );
}
