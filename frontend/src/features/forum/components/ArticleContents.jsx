import { useEffect, useRef, useState } from "react";
import { ArrowUp, ChevronDown, ListTree } from "lucide-react";

export default function ArticleContents({ sections }) {
  const [active, setActive] = useState(-1);
  const [open, setOpen] = useState(false);
  const nav = useRef(null);
  const toggle = useRef(null);

  useEffect(() => {
    const headings = sections.map(({ id }) => document.getElementById(id));
    // A shared link can arrive before the API has returned the article.
    const target = headings.find((h) => h && "#" + h.id === window.location.hash);
    target?.scrollIntoView({ block: "start" });

    let frame;
    function update() {
      const offset = parseFloat(getComputedStyle(headings[0]).scrollMarginTop) + 24;
      setActive(headings.findLastIndex((h) => h.getBoundingClientRect().top <= offset));
    }
    function schedule() {
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(update);
    }
    update();
    window.addEventListener("scroll", schedule, { passive: true });
    window.addEventListener("resize", schedule);
    return () => {
      window.removeEventListener("scroll", schedule);
      window.removeEventListener("resize", schedule);
      cancelAnimationFrame(frame);
    };
  }, [sections]);

  useEffect(() => {
    const list = nav.current.querySelector("ol");
    const item = list.querySelector('[aria-current="location"]');
    if (!item || !list.clientHeight) return;
    const top = item.offsetTop;
    if (top < list.scrollTop || top + item.offsetHeight > list.scrollTop + list.clientHeight) {
      list.scrollTop = top - list.clientHeight / 3;
    }
  }, [active, open]);

  function closeOnEscape(event) {
    if (open && event.key === "Escape") {
      setOpen(false);
      toggle.current.focus();
    }
  }

  return (
    <nav
      ref={nav}
      className="article-toc"
      aria-label="Mục lục bài viết"
      data-open={open}
      onKeyDown={closeOnEscape}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false);
      }}
    >
      <h2>
        <ListTree size={20} aria-hidden="true" />
        Mục lục
      </h2>
      <button
        ref={toggle}
        type="button"
        className="toc-toggle"
        aria-expanded={open}
        aria-controls="article-sections"
        onClick={() => setOpen(!open)}
      >
        <ListTree size={19} aria-hidden="true" />
        Mục lục
        <span>{sections[active]?.title || sections.length + " mục"}</span>
        <ChevronDown size={17} aria-hidden="true" />
      </button>
      <div id="article-sections">
        <ol>
          {sections.map(({ id, title }, i) => (
            <li key={id}>
              <a
                href={"#" + id}
                aria-current={active === i ? "location" : undefined}
                onClick={() => setOpen(false)}
              >
                <span aria-hidden="true">{String(i + 1).padStart(2, "0")}</span>
                {title}
              </a>
            </li>
          ))}
        </ol>
        <a className="toc-start" href="#article-start" onClick={() => setOpen(false)}>
          <ArrowUp size={15} aria-hidden="true" />
          Về đầu bài
        </a>
      </div>
    </nav>
  );
}
