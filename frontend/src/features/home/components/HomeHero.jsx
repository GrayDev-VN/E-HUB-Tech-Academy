import {
  ArrowRight,
  ArrowUpRight,
  Braces,
  ChartNoAxesCombined,
  Cloud,
  CodeXml,
  FileCode2,
  Layers,
  PanelsTopLeft,
} from "lucide-react";
import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";
import "../styles/HomeHero.css";

const icons = { ai: ChartNoAxesCombined, backend: Braces, cloud: Cloud, frontend: PanelsTopLeft };

function LearningJourney() {
  return (
    <div
      className="learning-journey"
      role="img"
      aria-label="Learn. Build. Grow. Hiểu bản chất, tự tay làm dự án và chia sẻ điều đã học."
      data-reveal=""
      data-reveal-delay="1"
    >
      <div className="console-frame">
        <div className="console-title" aria-hidden="true">
          <span className="console-lights">
            <i />
            <i />
            <i />
          </span>
          <span>
            <FileCode2 size={15} /> journey.ts
          </span>
          <CodeXml size={18} />
        </div>
        <div className="console-code" aria-hidden="true">
          <div className="code-comment">// Hành trình tại E-Hub</div>
          <div>
            <b>const</b> journey = {"{"}
          </div>
          <div className="code-indent">
            learn: <em>"Hiểu bản chất"</em>,
          </div>
          <div className="code-indent">
            build: <em>"Tự tay làm dự án"</em>,
          </div>
          <div className="code-indent">
            grow: <em>"Chia sẻ điều đã học"</em>,
          </div>
          <div>{"}"};</div>
          <div>
            <b>await</b> <strong>start</strong>(journey);
          </div>
        </div>
        <div className="journey-landscape">
          <p>
            Learn. Build. <span>Grow.</span>
          </p>
          <svg viewBox="0 0 540 130" preserveAspectRatio="none" aria-hidden="true">
            <defs>
              <linearGradient id="ridge" x2="0" y2="1">
                <stop stopColor="#5ce5f5" />
                <stop offset="1" stopColor="#3463fa" stopOpacity=".18" />
              </linearGradient>
            </defs>
            <path
              fill="#214da6"
              opacity=".55"
              d="M0 82 65 66 116 84 185 60 233 76 299 40 338 56 418 12 501 45 540 27V130H0Z"
            />
            <path
              fill="url(#ridge)"
              d="M0 111 92 82 154 95 231 65 270 76 351 36 390 50 454 21 540 60V130H0Z"
            />
            <path
              fill="#153888"
              d="M0 104 108 112 185 89 253 106 351 36 325 83 390 50 454 21 420 69 475 53 540 85V130H0Z"
            />
            <path
              fill="#0b2256"
              d="M0 111 92 99 208 120 290 88 350 109 414 81 477 96 540 57V130H0Z"
            />
            <path
              className="journey-trail"
              d="M0 111 92 82 154 95 231 65 270 76 351 36 390 50 454 21"
              pathLength="1"
            />
            <g fill="white" stroke="#83ffeb" strokeWidth="2">
              <circle cx="92" cy="82" r="3.2" />
              <circle cx="231" cy="65" r="3.2" />
              <circle cx="351" cy="36" r="3.2" />
              <circle cx="454" cy="21" r="4.5" />
              <circle cx="454" cy="21" r="11" fill="none" opacity=".48" />
            </g>
          </svg>
        </div>
      </div>
    </div>
  );
}

export default function HomeHero({ catalog, onOpenRegister, signedIn }) {
  return (
    <section className="home-hero" aria-labelledby="home-heading">
      <div className="home-container home-hero-grid">
        <div className="home-hero-copy" data-reveal="">
          <a className="home-hero-kicker" href="#khoa-hoc">
            <Layers size={17} aria-hidden="true" /> Khóa học tiêu biểu{" "}
            <ArrowRight size={15} aria-hidden="true" />
          </a>
          <h1 id="home-heading">
            Làm chủ công nghệ
            <br />
            cùng <span>E-Hub Academy</span>
          </h1>
          <p>
            Từ dòng code đầu tiên đến ứng dụng hoàn chỉnh. Học qua video, thực hành theo từng bài và
            trao đổi cùng cộng đồng E-Hub.
          </p>
          <div className="home-hero-actions">
            <a className="home-button home-button-primary" href="/courses">
              Khám phá khóa học <ArrowRight size={18} aria-hidden="true" />
            </a>
            {signedIn ? (
              <a className="home-button home-button-secondary" href="/profile">
                Khóa học của tôi
              </a>
            ) : (
              <button
                className="home-button home-button-secondary"
                type="button"
                onClick={onOpenRegister}
              >
                Bắt đầu học ngay
              </button>
            )}
          </div>
          <nav className="home-topic-shortcuts" aria-label="Khám phá theo công nghệ">
            <span>Chủ đề</span>
            {["Spring Boot", "React", "Python"].map((topic) => (
              <a key={topic} href={catalogUrl({ q: topic })}>
                {topic} <ArrowUpRight size={13} aria-hidden="true" />
              </a>
            ))}
          </nav>
        </div>
        <LearningJourney />
      </div>
      {catalog.categories?.length > 0 && (
        <nav className="home-container hero-tracks" aria-label="Danh mục khóa học">
          {catalog.categories.map(({ slug, name }) => {
            const Icon = icons[slug] ?? CodeXml;
            const count = (catalog.courses ?? []).filter(
              (course) => course.category === slug,
            ).length;
            return (
              <a key={slug} data-track={slug} href={catalogUrl({ categoryId: slug })}>
                <span>
                  <Icon size={23} aria-hidden="true" />
                </span>
                <div>
                  <strong>{name}</strong>
                  <small>{count} khóa học</small>
                </div>
                <ArrowUpRight size={17} aria-hidden="true" />
              </a>
            );
          })}
        </nav>
      )}
    </section>
  );
}
