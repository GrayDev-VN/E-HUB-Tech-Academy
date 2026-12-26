import { useEffect, useRef, useState } from "react";
import { ArrowLeft, ArrowRight, ChevronRight, LockKeyhole, Play, Video } from "lucide-react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CourseCover from "@/components/course/CourseCover.jsx";
import { request } from "@/services/liveApi.js";
import { learningUrl, courseDetailUrl, checkoutUrl } from "@/lib/routes.js";
import { formatCoursePrice } from "@/lib/format.js";
import LearningNotes from "@/features/learning/components/LearningNotes.jsx";
import LearningReview from "@/features/learning/components/LearningReview.jsx";
import DiscussionThread from "@/components/discussion/DiscussionThread.jsx";
import "@/styles/workspace.css";
import "../styles/LiveCoursePage.css";

const panels = [
  ["lesson-content", "Nội dung"],
  ["lesson-notes", "Ghi chú của tôi"],
  ["lesson-comments", "Bình luận"],
];

function currentSection() {
  if (typeof window === "undefined") return panels[0][0];
  const section = window.location.hash.slice(1);
  return panels.some(([id]) => id === section) ? section : panels[0][0];
}

function LearningVideos({ course, session }) {
  const [result, setResult] = useState(null);
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [actionError, setActionError] = useState("");
  const [selected, setSelected] = useState("");
  const [videoError, setVideoError] = useState(false);
  const [section, setSection] = useState(currentSection);
  const player = useRef(null);
  const [playbackSeconds, setPlaybackSeconds] = useState(0);
  const { token } = session;
  const path = `/courses/${course.id}`;

  useEffect(() => {
    const update = () => setSection(currentSection());
    window.addEventListener("hashchange", update);
    return () => window.removeEventListener("hashchange", update);
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    request(`${path}/learning`, { token, signal: controller.signal })
      .then((data) => {
        if (!controller.signal.aborted) {
          setVideoError(false);
          setPlaybackSeconds(0);
          setResult({ data, token, revision });
        }
      })
      .catch((error) => {
        if (!controller.signal.aborted) setResult({ error, token, revision });
      });
    return () => controller.abort();
  }, [path, token, revision]);

  async function enroll() {
    setBusy(true);
    setActionError("");
    try {
      await request(`${path}/enroll`, { token, method: "POST" });
      setRevision((value) => value + 1);
    } catch (error) {
      setActionError(error.message);
    } finally {
      setBusy(false);
    }
  }

  if (result?.token !== token || result?.revision !== revision)
    return <p className="live-course-surface" role="status">Đang tải video…</p>;
  if (result.error) {
    return (
      <div className="live-course-surface">
        <p role="alert">{result.error.message}</p>
        {result.error.status === 403 &&
          course.type === "FREE" &&
          session.user?.role === "LEARNER" && (
            <button className="home-button course-design-primary" disabled={busy} onClick={enroll}>
              {busy ? "Đang ghi danh…" : "Ghi danh miễn phí"}
            </button>
          )}
        {actionError && <p role="alert">{actionError}</p>}
      </div>
    );
  }

  const videos = result.data.videos;
  const index = Math.max(0, videos.findIndex(({ id }) => id === selected));
  const video = videos[index];
  if (!video) return <p>Khóa học chưa có video.</p>;
  function selectVideo(nextIndex) {
    if (nextIndex === index) return;
    setSelected(videos[nextIndex].id);
    setVideoError(false);
    setPlaybackSeconds(0);
  }
  return (
    <div className="live-learning-layout">
      <section className="live-lesson-player" aria-label="Video đang học">
        <video
        ref={player}
        key={video.playbackUrl}
        controls
        playsInline
        preload="metadata"
        src={video.playbackUrl}
        aria-label={video.title}
        onError={() => setVideoError(true)}
        onTimeUpdate={(event) => {
          setPlaybackSeconds(Math.floor(event.currentTarget.currentTime));
        }}
        />
        {videoError && <p role="alert">Trình phát chưa tải được video. Hãy lấy lại đường dẫn.</p>}
        <p className="live-video-position">Video {index + 1} / {videos.length}</p>
        <h2>{video.title}</h2>
        <div className="live-video-actions">
          <button type="button" className="home-button course-design-secondary" disabled={index === 0} onClick={() => selectVideo(index - 1)}>
            <ArrowLeft size={16} aria-hidden="true" /> Video trước
          </button>
          <button type="button" className="home-button course-design-secondary" disabled={index + 1 === videos.length} onClick={() => selectVideo(index + 1)}>
            Video sau <ArrowRight size={16} aria-hidden="true" />
          </button>
          {videoError && (
            <button type="button" className="home-button course-design-primary" onClick={() => setRevision((value) => value + 1)}>
              Lấy lại đường dẫn
            </button>
          )}
        </div>
      </section>
      <aside className="live-playlist live-course-surface" aria-labelledby="live-playlist-title">
        <header><h2 id="live-playlist-title">Nội dung khóa học</h2><p>{videos.length} video</p></header>
        <ol>
          {videos.map((item, videoIndex) => (
            <li key={item.id}>
              <button
                type="button"
                aria-current={item.id === video.id ? "true" : undefined}
                onClick={() => selectVideo(videoIndex)}
              >
                <span className="live-playlist-icon" aria-hidden="true">
                  {item.id === video.id ? <Play size={14} fill="currentColor" /> : videoIndex + 1}
                </span>
                <span>{item.title}</span>
              </button>
            </li>
          ))}
        </ol>
      </aside>
      <div className="live-lesson-panels">
        <nav className="live-lesson-tabs" aria-label="Thông tin phòng học">
          {panels.map(([id, label]) => (
            <a key={id} href={`#${id}`} aria-current={id === section ? "location" : undefined}>{label}</a>
          ))}
        </nav>
        <section id="lesson-content" className="live-course-surface live-lesson-section" tabIndex={-1}>
          <h2>Đề cương khóa học</h2>
          <p className="live-course-syllabus">{course.syllabusText}</p>
        </section>
        <section id="lesson-notes" className="live-course-surface live-lesson-section live-lesson-notes" tabIndex={-1}>
          <LearningNotes key={video.id} session={session} videoId={video.id} time={playbackSeconds}
            onSeek={(seconds) => {
              if (player.current) {
                player.current.currentTime = seconds;
                player.current.play().catch(() => {});
              }
            }}
          />
        </section>
        <section id="lesson-comments" className="live-course-surface live-lesson-section" tabIndex={-1}>
          <DiscussionThread scope="course" targetId={course.id} session={session} />
        </section>
        {session.user?.role === "LEARNER" && (
          <section className="live-course-surface live-lesson-section live-lesson-review">
            <LearningReview session={session} courseId={course.id} />
          </section>
        )}
      </div>
    </div>
  );
}

function CourseDetails({ course, session, onOpenAuth }) {
  const free = course.type === "FREE";
  const canOpen = free || session.user?.role === "ADMIN";
  const topics = (course.syllabusText || "").split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
  const createdAt = Date.parse(course.createdAt);
  return (
    <div className="live-detail-layout">
      <div className="live-detail-intro">
        <div className="live-detail-badges">
          <span className="catalog-design-badge" data-type={course.type}>{free ? "Miễn phí" : "Trả phí"}</span>
          <span>{course.categoryName}</span>
        </div>
        <h1>{course.title}</h1>
        <p>{course.description}</p>
        {course.video && (
          <div className="live-detail-preview">
            <Video size={30} aria-hidden="true" />
            <strong>{course.video.title}</strong>
            <span>Video đầu tiên của khóa học</span>
            <a className="home-button live-ink-button" href="#live-course-outline">Xem nội dung</a>
          </div>
        )}
      </div>
      <aside className="live-course-surface live-enrollment" aria-label="Học phí và ghi danh">
        <CourseCover course={course} />
        <strong className="live-price">{free ? "0 ₫" : formatCoursePrice(course.price)}</strong>
        {session.checking ? <p role="status">Đang kiểm tra phiên…</p> : !session.user ? (
          <button type="button" className="home-button course-design-primary" onClick={() => onOpenAuth("login")}>
            Đăng nhập để tham gia
          </button>
        ) : canOpen ? (
          <a className="home-button course-design-primary" href={learningUrl(course.id)}>Vào phòng học</a>
        ) : <><a className="home-button course-design-primary" href={checkoutUrl(course.id)}>Mua khóa học</a><a href={learningUrl(course.id)}>Đã mua? Vào học</a></>}
        {free && <p className="live-enrollment-note">Khóa miễn phí. Ghi danh bằng tài khoản E-HUB để xem các video.</p>}
        <dl className="live-course-facts">
          <div><dt>Danh mục</dt><dd>{course.categoryName}</dd></div>
          {Number.isFinite(createdAt) && <div>
            <dt>Ngày đăng</dt><dd>{new Intl.DateTimeFormat("vi-VN").format(createdAt)}</dd>
          </div>}
        </dl>
      </aside>
      <div id="live-course-outline" className="live-detail-outline">
        {topics.length > 0 && <section className="live-course-surface">
          <h2>Bạn sẽ học được gì</h2>
          {topics.length === 1 ? <p className="live-course-syllabus">{topics[0]}</p> : (
            <ul className="live-course-topics">
              {topics.map((topic, index) => <li key={index}>{topic}</li>)}
            </ul>
          )}
        </section>}
        {course.video && <section className="live-detail-lessons">
          <h2>Nội dung khóa học</h2>
          <div className="live-course-surface live-detail-video-row">
            <Play size={16} aria-hidden="true" /> <span>{course.video.title}</span>
            <small><LockKeyhole size={14} aria-hidden="true" /> Xem trong phòng học</small>
          </div>
        </section>}
      </div>
    </div>
  );
}

export default function LiveCoursePage({ course, catalog, session, onOpenAuth, learning, onNavigate }) {
  return (
    <div className={`home-page live-course-page ${learning ? "live-course-page--room" : "live-course-page--detail"}`}>
      <Header session={session} onOpenAuth={onOpenAuth} isCatalog isDetail />
      <main className="home-container live-course-main">
        {learning && course ? <div className="live-room-heading">
          <a href={courseDetailUrl(course.id)}><ArrowLeft size={16} aria-hidden="true" /> Chi tiết khóa học</a>
          <h1 className="live-course-room-title">{course.title}</h1>
        </div> : <nav className="live-course-breadcrumb" aria-label="Đường dẫn">
          <a href="/courses">Khóa học</a>
          {course && <>
            <ChevronRight size={14} aria-hidden="true" />
            <span>{course.categoryName}</span>
            <ChevronRight size={14} aria-hidden="true" />
            <span aria-current="page">{course.title}</span>
          </>}
        </nav>}
        {!course && <h1 className="live-course-room-title">Khóa học</h1>}
        {catalog.loading ? (
          <p role="status">Đang tải khóa học…</p>
        ) : catalog.error ? (
          <p role="alert">{catalog.error}</p>
        ) : !course ? (
          <p>Không tìm thấy khóa học.</p>
        ) : learning ? (
          session.checking ? (
            <p role="status">Đang kiểm tra phiên…</p>
          ) : session.user ? (
            <LearningVideos key={course.id} course={course} session={session} />
          ) : (
            <button className="home-button home-button-primary" onClick={() => onOpenAuth("login")}>
              Đăng nhập để học
            </button>
          )
        ) : (
          <CourseDetails course={course} session={session} onOpenAuth={onOpenAuth} />
        )}
      </main>
      {!learning && <Footer isCatalog onChooseCategory={(category) =>
        onNavigate(`/courses?categoryId=${encodeURIComponent(category)}`)} />}
    </div>
  );
}
