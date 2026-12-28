import { useEffect, useId, useState } from "react";
import { ArrowUpRight } from "lucide-react";
import { courseDetailUrl } from "@/lib/routes.js";

const picks = [
  {
    slug: "rest-api-java-spring",
    title: "Xây API với Spring Boot",
    copy: "Từ thiết kế tài nguyên đến kiểm thử API danh mục.",
    symbol: "</>",
    tag: "REST API",
  },
  {
    slug: "du-lieu-cho-bao-cao",
    title: "Từ dữ liệu đến báo cáo",
    copy: "Làm sạch dữ liệu và tổng hợp chỉ số cho dashboard.",
    symbol: "Σ",
    tag: "DATA",
  },
  {
    slug: "react-can-ban",
    title: "Bắt đầu với React",
    copy: "Xây bộ lọc khóa học bằng component, props và state.",
    symbol: "{ }",
    tag: "REACT",
  },
];

function PlatformArt({ symbol, tag }) {
  const gradient = useId();
  return (
    <svg className="spotlight-art" viewBox="0 0 490 260" aria-hidden="true">
      <defs>
        <linearGradient id={gradient + "-slab"} x2="1" y2="1">
          <stop stopColor="#82edff" />
          <stop offset=".5" stopColor="#458aff" />
          <stop offset="1" stopColor="#223cca" />
        </linearGradient>
        <linearGradient id={gradient + "-edge"}>
          <stop stopColor="#44baff" />
          <stop offset=".5" stopColor="#4168f2" />
          <stop offset=".51" stopColor="#1736c8" />
          <stop offset="1" stopColor="#0e2182" />
        </linearGradient>
      </defs>
      <g stroke="#91daff" strokeOpacity=".52" fill="none">
        <path d="M0 185 L114 126 H350 L470 64 M42 31 L405 220 M65 236 L431 45" />
        <ellipse
          cx="235"
          cy="143"
          rx="202"
          ry="77"
          transform="rotate(-12 235 143)"
          className="spotlight-orbit"
          strokeDasharray="4 7"
        />
        <ellipse
          cx="235"
          cy="143"
          rx="220"
          ry="85"
          transform="rotate(8 235 143)"
          strokeOpacity=".28"
        />
        <ellipse
          className="spotlight-signal"
          cx="235"
          cy="143"
          rx="220"
          ry="85"
          transform="rotate(8 235 143)"
          stroke="#85ffef"
          strokeOpacity="1"
          strokeWidth="3"
          strokeLinecap="round"
          pathLength="100"
          strokeDasharray="4 96"
        />
      </g>
      <g className="spotlight-stack">
        {[86, 43, 0].map((y) => (
          <g
            key={y}
            transform={"translate(235 " + (y + 87) + ")"}
            stroke="#aadeff"
            strokeWidth="1.3"
          >
            <path
              fill={"url(#" + gradient + "-edge)"}
              d="M-115 0v15q0 6 10 11l94 45q11 5 22 0l94-45q10-5 10-11V0Z"
            />
            <path
              fill={"url(#" + gradient + "-slab)"}
              d="M-105-9l94-45q11-5 22 0l94 45q20 9 0 18L11 54q-11 5-22 0L-105 9Q-125 0-105-9Z"
            />
            <path stroke="#89ffec" strokeLinecap="round" strokeWidth="4" d="M-94 23l21 10" />
          </g>
        ))}
      </g>
      <g fill="white" textAnchor="middle" fontWeight="800">
        <text className="spotlight-stack" x="235" y="101" fontSize="50" fontFamily="monospace">
          {symbol}
        </text>
        <g className="spotlight-tag" transform="translate(89 91) rotate(-8)">
          <rect x="-52" y="-18" width="104" height="36" rx="10" stroke="#99dcff" fill="#0b318f" />
          <text y="5" fontSize="14" letterSpacing="1.6">
            {tag}
          </text>
        </g>
        <g className="spotlight-chart" transform="translate(388 152) rotate(9)">
          <rect x="-30" y="-30" width="60" height="60" rx="16" fill="#c7f6ff" stroke="white" />
          <path
            d="M-14 12V0M0 12V-14M14 12V-6"
            stroke="#214bdb"
            strokeWidth="7"
            strokeLinecap="round"
          />
        </g>
        <circle cx="72" cy="194" r="5" fill="#77fceb" />
        <circle cx="397" cy="63" r="4" />
      </g>
    </svg>
  );
}

export default function CatalogSpotlight({ courses }) {
  const slides = picks
    .map((pick) => ({
      ...pick,
      course: courses.find((course) => course.slug === pick.slug),
    }))
    .filter((slide) => slide.course);
  const [index, setIndex] = useState(0);
  const [reducedMotion, setReducedMotion] = useState(true);
  const [focused, setFocused] = useState(false);
  const count = slides.length;
  const active = count ? index % count : 0;
  const previous = index > 0 && count > 1 ? (index - 1) % count : null;
  const paused = reducedMotion || focused || count < 2;

  useEffect(() => {
    const motion = window.matchMedia("(prefers-reduced-motion: reduce)");
    const sync = () => setReducedMotion(motion.matches);
    sync();
    motion.addEventListener("change", sync);
    return () => motion.removeEventListener("change", sync);
  }, []);

  useEffect(() => {
    if (paused) return;
    const timer = window.setInterval(() => setIndex((i) => i + 1), 5000);
    return () => window.clearInterval(timer);
  }, [paused]);

  if (!count) return null;
  return (
    <section
      className="catalog-spotlight"
      data-still={paused}
      aria-label="Khóa học nổi bật"
      onFocus={() => setFocused(true)}
      onBlur={() => setFocused(false)}
    >
      <div className="spotlight-track" aria-live="off">
        {slides.map((item, i) => (
          <div
            key={item.slug}
            className="spotlight-slide"
            data-slide={i === active ? "active" : i === previous ? "outgoing" : "waiting"}
            inert={i !== active}
          >
            <div className="spotlight-copy">
              <span>Khóa học nổi bật</span>
              <h2>{item.title}</h2>
              <p>{item.copy}</p>
              <a
                href={courseDetailUrl(item.course.id)}
                aria-label={"Xem khóa học " + item.course.title}
              >
                Xem khóa học <ArrowUpRight size={17} />
              </a>
            </div>
            <PlatformArt symbol={item.symbol} tag={item.tag} />
          </div>
        ))}
      </div>
    </section>
  );
}
