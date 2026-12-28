import { useState } from "react";
import {
  ArrowRight,
  ArrowUpRight,
  Braces,
  ChartNoAxesCombined,
  Cloud,
  CodeXml,
  Database,
  Layers,
  PanelsTopLeft,
  Terminal,
} from "lucide-react";
import { courseDetailUrl } from "@/lib/routes.js";
import { formatCoursePrice } from "@/lib/format.js";
import { catalogUrl } from "@/features/courses/utils/catalogCourses.js";
import "../styles/HomeHero.css";

const icons = { ai: ChartNoAxesCombined, backend: Braces, cloud: Cloud, frontend: PanelsTopLeft };

function CourseConsole({ catalog }) {
  const [free, setFree] = useState(true);
  const matches = (catalog.courses ?? []).filter((course) =>
    free ? course.price === 0 : course.price > 0,
  );

  return (
    <section
      className="course-console"
      aria-label="Khám phá khóa học theo học phí"
      data-reveal=""
      data-reveal-delay="1"
    >
      <div className="console-frame">
        <div className="console-title">
          <span className="console-lights" aria-hidden="true">
            <i />
            <i />
            <i />
          </span>
          <span>
            <Database size={14} aria-hidden="true" /> courses.sql
          </span>
          <CodeXml size={18} aria-hidden="true" />
        </div>
        <div className="console-code" aria-hidden="true">
          <div>
            <b>SELECT</b> title, price
          </div>
          <div>
            <b>FROM</b> <em>courses</em>
          </div>
          <div>
            <b>WHERE</b> price {free ? "=" : ">"} <strong>0</strong>
          </div>
          <div>
            <b>LIMIT</b> <strong>3</strong>;
          </div>
        </div>
        <div className="console-output">
          <div className="console-bar">
            <span>
              <Terminal size={16} aria-hidden="true" /> Kết quả
            </span>
            <div role="group" aria-label="Chọn học phí">
              <button type="button" aria-pressed={free} onClick={() => setFree(true)}>
                Miễn phí
              </button>
              <button type="button" aria-pressed={!free} onClick={() => setFree(false)}>
                Trả phí
              </button>
            </div>
          </div>
          <div className="console-rows" aria-live="polite">
            {catalog.loading ? (
              <p>Đang tải khóa học…</p>
            ) : catalog.error ? (
              <p>Chưa tải được danh sách khóa học.</p>
            ) : matches.length ? (
              matches.slice(0, 3).map((course) => (
                <a key={course.id} href={courseDetailUrl(course.id)}>
                  <span>{course.title}</span>
                  <strong>{formatCoursePrice(course.price)}</strong>
                  <ArrowUpRight size={16} aria-hidden="true" />
                </a>
              ))
            ) : (
              <p>Chưa có khóa học phù hợp.</p>
            )}
          </div>
          <a className="console-all" href={catalogUrl({ priceType: free ? "FREE" : "PAID" })}>
            Xem tất cả khóa học {free ? "miễn phí" : "trả phí"}{" "}
            <ArrowRight size={15} aria-hidden="true" />
          </a>
        </div>
      </div>
    </section>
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
        <CourseConsole catalog={catalog} />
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
