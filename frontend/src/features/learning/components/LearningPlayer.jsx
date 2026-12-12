import { useEffect, useRef, useState } from "react";
import { BookOpen, Maximize2, Pause, Play, RotateCcw, RotateCw } from "lucide-react";
import CourseArtwork from "@/components/course/CourseArtwork.jsx";
import { timestampLabel } from "@/lib/dateTime.js";
const PREVIEW_DURATION = 180;
export default function LearningPlayer({ video, artwork, time, onTimeChange }) {
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [feedback, setFeedback] = useState("");
  const frame = useRef(null);
  const media = useRef(null);
  const timeRef = useRef(time);
  useEffect(() => {
    timeRef.current = time;
    if (video.url && media.current && Math.abs(media.current.currentTime - time) > 1)
      media.current.currentTime = time;
  }, [time, video.url]);
  useEffect(() => {
    if (video.url || !playing) return;
    const timer = window.setInterval(() => {
      const next = Math.min(PREVIEW_DURATION, timeRef.current + speed);
      timeRef.current = next;
      onTimeChange(next);
      if (next >= PREVIEW_DURATION) setPlaying(false);
    }, 1000);
    return () => window.clearInterval(timer);
  }, [video.url, playing, speed, onTimeChange]);
  function seek(value) {
    const next = Math.max(
      0,
      Math.min(video.url ? media.current?.duration || PREVIEW_DURATION : PREVIEW_DURATION, value),
    );
    if (media.current && video.url) media.current.currentTime = next;
    timeRef.current = next;
    onTimeChange(next);
  }
  async function fullscreen() {
    try {
      if (document.fullscreenElement) await document.exitFullscreen();
      else await frame.current.requestFullscreen();
    } catch {
      setFeedback("Trình duyệt chưa hỗ trợ mở toàn màn hình tại đây.");
    }
  }
  function toggle() {
    if (timeRef.current >= PREVIEW_DURATION) seek(0);
    setPlaying((p) => !p);
  }
  return (
    <div
      className="learning-player"
      ref={frame}
      onKeyDown={(e) => {
        if (e.target.closest("input,select,button,textarea") || video.url) return;
        if ([" ", "k", "j", "l"].includes(e.key.toLowerCase())) {
          e.preventDefault();
          if ([" ", "k"].includes(e.key.toLowerCase())) toggle();
          else seek(timeRef.current + (e.key.toLowerCase() === "j" ? -10 : 10));
        }
      }}
      tabIndex={0}
      aria-label="Trình phát video; mô phỏng khi chưa có nguồn video"
    >
      {video.url ? (
        <video
          ref={media}
          src={video.url}
          controls
          preload="metadata"
          onTimeUpdate={(e) => onTimeChange(e.currentTarget.currentTime)}
          onError={() =>
            setFeedback(
              "Không tải được video. Vui lòng xin lại quyền truy cập khi kết nối hệ thống.",
            )
          }
        />
      ) : (
        <>
          <div className={`learning-simulation${playing ? " is-playing" : ""}`}>
            <CourseArtwork variant={artwork} />
            <div className="learning-player-overlay">
              <span className="learning-player-preview-label">
                MÔ PHỎNG PLAYER · CHƯA CÓ NGUỒN VIDEO
              </span>
              <span className="learning-player-scene-icon">
                <BookOpen size={34} />
              </span>
              <h2>{video.title}</h2>
              <p>Thử phát, tua thời gian và tạo ghi chú theo thời điểm.</p>
              <button
                type="button"
                onClick={toggle}
                aria-label={playing ? "Tạm dừng mô phỏng" : "Phát mô phỏng"}
              >
                {playing ? <Pause size={24} /> : <Play size={24} />}
              </button>
            </div>
          </div>
          <div className="learning-player-controls">
            <input
              type="range"
              min={0}
              max={PREVIEW_DURATION}
              step={1}
              value={Math.floor(time)}
              onChange={(e) => seek(Number(e.target.value))}
              aria-label="Tua thời gian mô phỏng"
            />
            <div>
              <button type="button" onClick={toggle} aria-label={playing ? "Tạm dừng" : "Phát"}>
                {playing ? <Pause size={17} /> : <Play size={17} />}
              </button>
              <button type="button" onClick={() => seek(time - 10)} aria-label="Lùi 10 giây">
                <RotateCcw size={16} />
              </button>
              <button type="button" onClick={() => seek(time + 10)} aria-label="Tiến 10 giây">
                <RotateCw size={16} />
              </button>
              <span>
                {timestampLabel(time)} / {timestampLabel(PREVIEW_DURATION)}
              </span>
              <label>
                Tốc độ
                <select value={speed} onChange={(e) => setSpeed(Number(e.target.value))}>
                  <option value={0.5}>0.5×</option>
                  <option value={1}>1×</option>
                  <option value={1.5}>1.5×</option>
                  <option value={2}>2×</option>
                </select>
              </label>
              <button type="button" onClick={fullscreen} aria-label="Bật hoặc tắt toàn màn hình">
                <Maximize2 size={18} />
              </button>
            </div>
          </div>
        </>
      )}
      {feedback && (
        <p className="learning-player-feedback" role="status">
          {feedback}
        </p>
      )}
    </div>
  );
}
