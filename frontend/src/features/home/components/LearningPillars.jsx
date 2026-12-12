import { BookOpen, FileText, MessagesSquare, NotebookPen } from "lucide-react";

const pillars = [
  {
    icon: BookOpen,
    title: "Học từ nền tảng",
    description:
      "Theo dõi video và tìm hiểu từng khái niệm trong ngữ cảnh thực tế. Xây nền tảng để tự tin tiếp cận những chủ đề chuyên sâu hơn.",
    link: "Khám phá nội dung",
    href: "#khoa-hoc",
    color: "blue",
  },
  {
    icon: NotebookPen,
    title: "Ghi chú kiến thức",
    description:
      "Lưu lại những điều quan trọng theo thời điểm trong video. Ghi chú riêng giúp bạn dễ dàng tìm lại phần kiến thức cần ôn tập.",
    link: "Bắt đầu học tập",
    color: "teal",
  },
  {
    icon: MessagesSquare,
    title: "Diễn đàn tri thức",
    description:
      "Đặt câu hỏi, chia sẻ góc nhìn và trao đổi cùng cộng đồng. Những cuộc thảo luận giúp việc học không dừng lại ở một video.",
    link: "Kết nối cộng đồng",
    color: "blue",
  },
  {
    icon: FileText,
    title: "Tài liệu đồng hành",
    description:
      "Kết hợp video với tài liệu đi kèm để hệ thống hóa kiến thức. Chủ động đọc, tự thực hành và tiếp tục khám phá theo nhu cầu của bạn.",
    link: "Tìm khóa học phù hợp",
    href: "#goi-y",
    color: "amber",
  },
];

export default function LearningPillars({ onOpenAuth }) {
  return (
    <section className="home-pillars" id="triet-ly" aria-labelledby="pillars-heading">
      <div className="home-container">
        <div className="home-section-centered" data-reveal="">
          <span className="home-eyebrow">TRIẾT LÝ ĐÀO TẠO</span>
          <h2 id="pillars-heading">4 trụ cột cho hành trình học công nghệ</h2>
          <p>
            Kết hợp việc học, ghi chú, tài liệu và trao đổi kiến thức. Hiểu rõ điều đang làm để từng
            bước xây dựng năng lực thực tế.
          </p>
        </div>
        <div className="home-pillar-grid">
          {pillars.map(({ icon: Icon, title, description, link, href, color }, index) => (
            <article
              className={`home-pillar home-pillar--${color}`}
              key={title}
              data-reveal=""
              data-reveal-delay={index}
            >
              <span className="home-pillar-icon">
                <Icon size={24} aria-hidden="true" />
              </span>
              <h3>{title}</h3>
              <p>{description}</p>
              {href ? (
                <a href={href}>{link}</a>
              ) : (
                <button type="button" onClick={() => onOpenAuth("register")}>
                  {link}
                </button>
              )}
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
