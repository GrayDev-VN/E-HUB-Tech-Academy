import { learningUrl } from "@/lib/routes.js";
import { LockKeyhole, Play, Video } from "lucide-react";

export default function CourseVideos({ videos, courseId, onSignIn }) {
  return (
    <section
      className="course-section course-videos"
      id="course-videos"
      aria-labelledby="course-videos-title"
      data-reveal=""
    >
      <div className="course-section-heading">
        <div>
          <span className="home-eyebrow">HỌC THEO TỪNG NỘI DUNG</span>
          <h2 id="course-videos-title">Danh sách video</h2>
        </div>
        <span className="course-format">
          <Video size={14} aria-hidden="true" />
          {videos.length} video mẫu
        </span>
      </div>
      <p className="course-section-description">
        Mỗi video tập trung vào một nội dung cụ thể. Đăng nhập và đăng ký khóa học để bắt đầu xem.
      </p>
      <ol className="course-video-list">
        {videos.map((video, index) => (
          <li key={video.id}>
            <span className="course-video-number">{String(index + 1).padStart(2, "0")}</span>
            <span className="course-video-play">
              <Play size={15} aria-hidden="true" />
            </span>
            <div>
              <h3>{video.title}</h3>
              <span>Video học tập</span>
            </div>
            <button
              type="button"
              onClick={onSignIn}
              aria-label={`Đăng nhập để xem video: ${video.title}`}
            >
              <LockKeyhole size={15} aria-hidden="true" />
              <span>Đăng nhập để xem</span>
            </button>
          </li>
        ))}
      </ol>
      <a className="home-button home-button-secondary" href={learningUrl(courseId)}>
        Mở phòng học mẫu
      </a>
      <p className="home-preview-label">
        Tên video minh họa; bản xem trước chưa có nguồn video để phát.
      </p>
    </section>
  );
}
