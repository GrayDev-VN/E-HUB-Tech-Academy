import {
  ArrowUpRight,
  BookOpen,
  CirclePlay,
  CodeXml,
  FileText,
  MessagesSquare,
  NotebookPen,
  Users,
} from "lucide-react";

const capabilities = [
  {
    icon: CirclePlay,
    label: "Nội dung khóa học",
    value: "Video & tài liệu",
    detail: "Học theo nhịp độ phù hợp với bạn",
  },
  {
    icon: BookOpen,
    label: "Lựa chọn học tập",
    value: "FREE / PAID",
    detail: "Khóa miễn phí và khóa có học phí",
  },
  {
    icon: NotebookPen,
    label: "Hệ thống kiến thức",
    value: "Ghi chú riêng",
    detail: "Lưu ghi chú theo thời điểm video",
  },
  {
    icon: MessagesSquare,
    label: "Trao đổi kiến thức",
    value: "Hỏi & chia sẻ",
    detail: "Bình luận khóa học và diễn đàn",
  },
];

export default function HomeHero({ onOpenRegister }) {
  return (
    <>
      <div className="home-announcement">
        <div className="home-container">
          <p>
            <span>Khám phá</span>Cùng E-Hub xây nền tảng công nghệ vững chắc
          </p>
          <a href="#khoa-hoc">Xem khóa học tiêu biểu</a>
        </div>
      </div>
      <section className="home-hero" aria-labelledby="home-heading">
        <div className="home-container home-hero-grid">
          <div className="home-hero-copy" data-reveal="">
            <span className="home-community-badge">
              <Users size={15} aria-hidden="true" /> CỘNG ĐỒNG KỸ SƯ &amp; NGƯỜI HỌC CÔNG NGHỆ
            </span>
            <h1 id="home-heading">
              Làm chủ Công nghệ Cao
              <br />
              cùng <span>E-Hub Academy</span>
            </h1>
            <p>
              Nền tảng học tập dành cho kỹ sư công nghệ. Khám phá Microservices, Cloud và AI qua
              khóa học chuyên sâu, video, tài liệu và những cuộc trao đổi cùng cộng đồng.
            </p>
            <div className="home-hero-actions">
              <a className="home-button home-button-primary" href="/courses">
                Khám phá khóa học ngay <ArrowUpRight size={18} aria-hidden="true" />
              </a>
              <button
                className="home-button home-button-secondary"
                type="button"
                onClick={onOpenRegister}
              >
                Bắt đầu hành trình học
              </button>
            </div>
            <nav className="home-topic-shortcuts" aria-label="Khám phá theo công nghệ">
              <span>Bạn muốn học gì?</span>
              <a href="/courses?q=Spring">
                Spring Boot <ArrowUpRight size={13} aria-hidden="true" />
              </a>
              <a href="/courses?q=Cloud">
                Cloud <ArrowUpRight size={13} aria-hidden="true" />
              </a>
              <a href="/courses?q=AI">
                AI <ArrowUpRight size={13} aria-hidden="true" />
              </a>
            </nav>
            <div className="home-hero-details">
              <span>
                <BookOpen size={17} aria-hidden="true" /> Học qua video &amp; tài liệu
              </span>
              <span>
                <MessagesSquare size={17} aria-hidden="true" /> Trao đổi cùng cộng đồng
              </span>
            </div>
          </div>
          <div className="home-code-scene" aria-hidden="true" data-reveal="" data-reveal-delay="2">
            <div className="home-code-window">
              <div className="home-code-toolbar">
                <span className="home-window-dots">
                  <i />
                  <i />
                  <i />
                </span>
                <span>learning://your-next-chapter.ts</span>
                <CodeXml size={16} />
              </div>
              <div className="home-code-body">
                <p>
                  <span className="home-code-purple">import</span> {"{"} learn, practice {"}"}{" "}
                  <span className="home-code-purple">from</span>{" "}
                  <span className="home-code-mint">'@ehub/journey'</span>;
                </p>
                <span className="home-code-comment">// Xây nền tảng vững chắc, từng bước một</span>
                <p>
                  <span className="home-code-purple">const</span> journey = {"{"}
                </p>
                <p className="home-code-indent">
                  topics: [<span className="home-code-mint">'Microservices', 'Cloud', 'AI'</span>],
                </p>
                <p className="home-code-indent">
                  foundation: <span className="home-code-mint">'understand the why'</span>,
                </p>
                <p className="home-code-indent">
                  mindset: <span className="home-code-mint">'learn by building'</span>,
                </p>
                <p className="home-code-indent">
                  nextStep: <span className="home-code-mint">'start today'</span>
                </p>
                <p>{"}"};</p>
                <span className="home-code-comment home-code-comment--mint">
                  // Học. Thực hành. Ghi lại điều bạn hiểu.
                </span>
                <p>
                  <span className="home-code-purple">await</span> learn(journey.topics);
                </p>
                <p>
                  <span className="home-code-purple">await</span> practice(
                  <span className="home-code-mint">'one step at a time'</span>);
                </p>
                <p className="home-code-command">
                  <span>❯</span> buildYourNextChapter()
                  <span className="home-code-cursor" />
                </p>
              </div>
              <div className="home-code-footer">
                <FileText size={14} />
                <span>Mỗi kiến thức mới, một bước tiến.</span>
              </div>
            </div>
            <div className="home-floating-note">
              <span>
                <BookOpen size={22} />
              </span>
              <div>
                <strong>Học theo nhịp của bạn</strong>
                <small>Video, tài liệu và ghi chú cá nhân</small>
              </div>
            </div>
          </div>
        </div>
        <div className="home-container home-capabilities">
          {capabilities.map(({ icon: Icon, label, value, detail }, index) => (
            <article key={label} data-reveal="" data-reveal-delay={index}>
              <div>
                <span>{label}</span>
                <Icon size={19} aria-hidden="true" />
              </div>
              <strong>{value}</strong>
              <p>{detail}</p>
            </article>
          ))}
        </div>
      </section>
    </>
  );
}
