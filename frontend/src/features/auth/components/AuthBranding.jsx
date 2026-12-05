import { BadgeCheck, Shield, Route, Zap, SquareTerminal, Cloud, CodeXml } from "lucide-react";
import FeatureCard from "./FeatureCard.jsx";
import "./AuthBranding.css";

const features = [
  {
    id: "roadmap",
    icon: Route,
    title: "Khóa học phù hợp",
    description: "Khám phá khóa học, tìm kiếm và lọc theo nhu cầu học tập.",
  },
  {
    id: "sandbox",
    icon: Zap,
    title: "Tiếp tục hành trình học",
    description: "Truy cập video và tài liệu khi đã đăng ký khóa học hợp lệ.",
  },
];

function AuthBranding() {
  return (
    <section className="login-branding">
      <div className="branding-top">
        <div className="brand-header">
          <div className="brand-logo-box">
            <SquareTerminal size={28} strokeWidth={2.5} aria-hidden="true" />
          </div>
          <div className="brand-titles">
            <span className="brand-name">E-Hub</span>
            <span className="brand-subtitle">TECH ACADEMY</span>
          </div>
        </div>

        <div className="brand-badge">
          <BadgeCheck size={15} />
          <span>Chuẩn Đào Tạo Công Nghệ Cao</span>
        </div>

        <h2>Kiến tạo Kỹ sư Phần mềm</h2>

        <p className="brand-specialties">Microservices, Cloud &amp; AI</p>
        <p className="brand-description">
          Học từ nền tảng đến thực chiến, sẵn sàng cho bước tiến tiếp theo trong sự nghiệp.
        </p>
      </div>

      <div className="tech-scene" aria-hidden="true">
        <span className="tech-orbit tech-orbit-one" />
        <span className="tech-orbit tech-orbit-two" />
        <div className="tech-terminal">
          <div className="terminal-toolbar">
            <span />
            <span />
            <span />
            <small>your-next-chapter.ts</small>
          </div>
          <div className="terminal-code">
            <span className="code-comment">// Một bước gần hơn đến mục tiêu</span>
            <br />
            <span className="code-purple">const</span> future = {"{"}
            <br />
            &nbsp;&nbsp;skills: <span className="code-mint">'limitless'</span>,<br />
            &nbsp;&nbsp;ready: <span className="code-purple">true</span>
            <br />
            {"}"};<br />
            <span className="terminal-prompt">❯</span> startLearning()
            <span className="terminal-cursor" />
          </div>
        </div>
        <span className="tech-chip tech-chip-cloud">
          <Cloud size={14} /> Cloud
        </span>
        <span className="tech-chip tech-chip-code">
          <CodeXml size={14} /> Build your future
        </span>
      </div>

      <div className="brand-features">
        {features.map((feature) => {
          const Icon = feature.icon;

          return (
            <FeatureCard
              key={feature.id}
              icon={<Icon size={20} />}
              title={feature.title}
              description={feature.description}
            />
          );
        })}
      </div>

      <footer className="branding-footer">
        <div className="branding-security">
          <Shield size={16} fill="currentColor" />
          <span>Hệ thống bảo vệ dữ liệu học viên</span>
        </div>
      </footer>
    </section>
  );
}

export default AuthBranding;
