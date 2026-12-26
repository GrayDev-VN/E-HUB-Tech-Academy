import AccountAvatar from "@/components/layout/AccountAvatar.jsx";
import { useCallback, useState } from "react";
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  Check,
  ChevronLeft,
  ChevronRight,
  FileText,
  ListVideo,
  MessageCircle,
  Moon,
  NotebookPen,
  Play,
  Sun,
} from "lucide-react";
import EHubLogoMark from "@/components/layout/EHubLogoMark.jsx";
import LearningPlayer from "../components/LearningPlayer.jsx";
import LearningNotes from "../components/LearningNotes.jsx";
import LearningResources from "../components/LearningResources.jsx";
import LearningReview from "../components/LearningReview.jsx";
import DiscussionThread from "@/components/discussion/DiscussionThread.jsx";
import { getCourseVideos, getCoursePresentation } from "@/services/courseService.js";

import { courseDetailUrl, learningUrl } from "@/lib/routes.js";

import "@/styles/workspace.css";
import "../styles/LearningPage.css";
const tabs = [
  { id: "overview", label: "Tổng quan", icon: BookOpen },
  { id: "resources", label: "Tài liệu", icon: FileText },
  { id: "notes", label: "Ghi chú riêng", icon: NotebookPen },
  { id: "discussion", label: "Hỏi đáp", icon: MessageCircle },
];
export default function LearningPage({ course, search, workspace, onNavigate, onOpenAuth, session }) {
  const videos = course ? getCourseVideos(course.id) : [];
  const requested = new URLSearchParams(search).get("video");
  const index = Math.max(
    0,
    videos.findIndex((v) => v.id === requested),
  );
  const video = videos[index];
  const presentation = course ? getCoursePresentation(course) : null;
  const [tab, setTab] = useState("overview");
  const [playback, setPlayback] = useState({ id: video?.id, seconds: 0 });
  const time = playback.id === video?.id ? playback.seconds : 0;
  const setTime = useCallback((seconds) => setPlayback({ id: video?.id, seconds }), [video?.id]);
  const [dark, setDark] = useState(false);
  function selectVideo(id) {
    setTime(0);
    onNavigate(learningUrl(course.id, id), { scroll: false });
  }
  function tabKey(event, currentIndex) {
    if (!["ArrowRight", "ArrowLeft", "Home", "End"].includes(event.key)) return;
    event.preventDefault();
    const next =
      event.key === "Home"
        ? 0
        : event.key === "End"
          ? tabs.length - 1
          : (currentIndex + (event.key === "ArrowRight" ? 1 : -1) + tabs.length) % tabs.length;
    setTab(tabs[next].id);
    document.getElementById(`learning-tab-${tabs[next].id}`)?.focus();
  }
  return (
    <div className={`home-page workspace-page learning-page${dark ? " is-dark" : ""}`}>
      <a className="home-skip-link" href="#learning-content">
        Đến nội dung phòng học
      </a>
      <header className="learning-header">
        <a href="/" className="learning-brand" aria-label="Trang chủ E-Hub">
          <EHubLogoMark />
          <strong>E-Hub</strong>
        </a>
        <span className="learning-header-course">{course?.title || "Phòng học"}</span>
        <a href="/forum">Diễn đàn</a>
        <button
          type="button"
          onClick={() => setDark((p) => !p)}
          aria-label={dark ? "Dùng giao diện sáng" : "Dùng giao diện tối"}
        >
          {dark ? <Sun size={19} /> : <Moon size={19} />}
        </button>
        {session?.user?.role === "ADMIN" && <a href="/admin">Về quản trị</a>}
        {session?.user ? (
          <AccountAvatar
            key={session.user.id}
            user={session.user}
            session={session}
            onOpenAuth={onOpenAuth}
          />
        ) : (
          <button type="button" className="learning-account" onClick={() => onOpenAuth("login")}>
            Đăng nhập
          </button>
        )}
      </header>
      <div className="workspace-preview-notice">
        <div>
          <span>PHÒNG HỌC MẪU</span>Player được mô phỏng khi chưa có nguồn video. Ghi chú, đánh giá{" "}
          {import.meta.env.VITE_PREVIEW_COURSE_ID &&
          course?.id === import.meta.env.VITE_PREVIEW_COURSE_ID
            ? "chỉ giữ trong phiên này. Bình luận khóa học được lưu trên hệ thống."
            : "và hỏi đáp chỉ giữ trong phiên này."}
        </div>
      </div>
      <main id="learning-content" tabIndex={-1}>
        {!course || !video ? (
          <div className="workspace-empty">
            <BookOpen size={36} />
            <h1>Chưa tìm thấy nội dung học.</h1>
            <p>Chọn một khóa học để mở phòng học mẫu.</p>
            <a href="/courses" className="home-button home-button-primary">
              Khám phá khóa học
            </a>
          </div>
        ) : (
          <>
            <div className="learning-topbar">
              <a href={courseDetailUrl(course.id)}>
                <ArrowLeft size={14} />
                Về chi tiết khóa học
              </a>
              <div>
                <span>
                  Video {index + 1} / {videos.length}
                </span>
                <a href="/forum/new">
                  Đặt câu hỏi
                  <ArrowRight size={13} />
                </a>
              </div>
            </div>
            <div className="learning-layout">
              <div className="learning-main-column">
                <div className="learning-video-heading">
                  <span>ĐANG CHỌN · VIDEO {String(index + 1).padStart(2, "0")}</span>
                  <h1>{video.title}</h1>
                </div>
                <LearningPlayer
                  key={video.id}
                  video={video}
                  artwork={course.artwork}
                  time={time}
                  onTimeChange={setTime}
                />
                <div className="learning-video-navigation">
                  <button
                    type="button"
                    disabled={index === 0}
                    onClick={() => selectVideo(videos[index - 1].id)}
                  >
                    <ChevronLeft size={16} />
                    Video trước
                  </button>
                  <span>Chọn nội dung theo nhịp độ của bạn</span>
                  <button
                    type="button"
                    disabled={index === videos.length - 1}
                    onClick={() => selectVideo(videos[index + 1].id)}
                  >
                    Video tiếp theo
                    <ChevronRight size={16} />
                  </button>
                </div>
                <div className="learning-tabs" role="tablist" aria-label="Nội dung hỗ trợ học tập">
                  {tabs.map(({ id, label, icon: Icon }, tabIndex) => (
                    <button
                      key={id}
                      id={`learning-tab-${id}`}
                      type="button"
                      role="tab"
                      aria-selected={tab === id}
                      aria-controls="learning-tab-panel"
                      tabIndex={tab === id ? 0 : -1}
                      onClick={() => setTab(id)}
                      onKeyDown={(e) => tabKey(e, tabIndex)}
                    >
                      <Icon size={16} />
                      {label}
                      {id === "notes" && (
                        <small>
                          {
                            workspace.notes.filter(
                              (n) => n.courseId === course.id && n.videoId === video.id,
                            ).length
                          }
                        </small>
                      )}
                    </button>
                  ))}
                </div>
                <section
                  id="learning-tab-panel"
                  className="learning-tab-panel"
                  role="tabpanel"
                  aria-labelledby={`learning-tab-${tab}`}
                  tabIndex={0}
                >
                  {tab === "overview" && (
                    <>
                      <section className="workspace-panel learning-overview">
                        <span className="workspace-eyebrow">HIỂU NỘI DUNG, RỒI THỬ LÀM</span>
                        <h2>{video.title}</h2>
                        <p>{presentation.syllabusNotes[index] || course.description}</p>
                        <div className="learning-outcomes">
                          {presentation.outcomes.map((item) => (
                            <div key={item}>
                              <Check size={16} />
                              <span>{item}</span>
                            </div>
                          ))}
                        </div>
                      </section>
                      <LearningReview workspace={workspace} courseId={course.id} />
                    </>
                  )}
                  {tab === "resources" && <LearningResources course={course} />}
                  {tab === "notes" && (
                    <LearningNotes
                      key={video.id}
                      workspace={workspace}
                      courseId={course.id}
                      videoId={video.id}
                      time={time}
                      onSeek={setTime}
                    />
                  )}
                  {tab === "discussion" && (
                    <DiscussionThread workspace={workspace} scope="course" targetId={course.id} />
                  )}
                </section>
              </div>
              <aside className="learning-sidebar">
                <div className="learning-sidebar-heading">
                  <h2>
                    <ListVideo size={19} />
                    Video khóa học
                  </h2>
                  <span>{videos.length} video</span>
                </div>
                <p>Danh sách phẳng · chọn video để chuyển nội dung.</p>
                <ol>
                  {videos.map((item, number) => (
                    <li key={item.id}>
                      <button
                        type="button"
                        aria-current={item.id === video.id ? "true" : undefined}
                        onClick={() => selectVideo(item.id)}
                      >
                        <span>
                          {item.id === video.id ? (
                            <Play size={14} />
                          ) : (
                            String(number + 1).padStart(2, "0")
                          )}
                        </span>
                        <div>
                          <strong>{item.title}</strong>
                          <small>{item.id === video.id ? "Đang chọn" : "Nội dung minh họa"}</small>
                        </div>
                      </button>
                    </li>
                  ))}
                </ol>
                <div className="learning-sidebar-tip">
                  <NotebookPen size={20} />
                  <h3>Biến điều vừa xem thành điều nhớ lâu.</h3>
                  <p>Dừng lại một chút, ghi một ý chính và thử nêu một ví dụ của riêng bạn.</p>
                  <button type="button" onClick={() => setTab("notes")}>
                    Tạo ghi chú
                    <ArrowRight size={13} />
                  </button>
                </div>
              </aside>
            </div>
          </>
        )}
      </main>
    </div>
  );
}
