import {
  ArrowRight,
  Check,
  CircleCheck,
  FileText,
  NotebookPen,
  Sparkles,
  Video,
} from "lucide-react";

export default function ConfirmationHero({ course, onStart }) {
  return (
    <section className="confirmation-hero" aria-labelledby="confirmation-title">
      <div className="confirmation-confetti" aria-hidden="true">
        {Array.from({ length: 18 }, (_, index) => (
          <span
            key={index}
            style={{
              "--piece": index,
              "--piece-x": `${12 + ((index * 19) % 78)}%`,
              "--piece-delay": `${(index % 6) * 90}ms`,
            }}
          />
        ))}
      </div>
      <div className="confirmation-hero-check" aria-hidden="true">
        <CircleCheck size={48} strokeWidth={1.8} />
        <span>
          <Sparkles size={13} />
        </span>
      </div>
      <span className="confirmation-hero-eyebrow">
        <Check size={13} aria-hidden="true" />
        THANH TOÁN & KÍCH HOẠT HOÀN TẤT · MÔ PHỎNG
      </span>
      <h1 id="confirmation-title">
        Một bước tiến mới.
        <br />
        <span>Hành trình học đã sẵn sàng!</span>
      </h1>
      <p>
        Chúc mừng bạn đã đăng ký <strong>{course.title}</strong>.
        <br className="confirmation-hero-break" /> Bắt đầu từ video đầu tiên và khám phá theo nhịp
        độ của bạn.
      </p>
      <div className="confirmation-hero-actions">
        <button className="home-button home-button-primary" type="button" onClick={onStart}>
          Bắt đầu học ngay
          <ArrowRight size={18} aria-hidden="true" />
        </button>
        <a className="home-button home-button-secondary" href="#confirmation-enrollment">
          Xem thông tin ghi danh
        </a>
      </div>
      <div className="confirmation-hero-features">
        <span>
          <Video size={14} aria-hidden="true" />
          Video theo từng nội dung
        </span>
        <span>
          <NotebookPen size={14} aria-hidden="true" />
          Ghi chú cá nhân
        </span>
        <span>
          <FileText size={14} aria-hidden="true" />
          Tài liệu đi kèm
        </span>
      </div>
    </section>
  );
}
