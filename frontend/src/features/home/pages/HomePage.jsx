import { useEffect, useState } from "react";
import Header from "@/components/layout/Header.jsx";
import HomeHero from "../components/HomeHero.jsx";
import LearningPillars from "../components/LearningPillars.jsx";
import FeaturedCourses from "../components/FeaturedCourses.jsx";
import LearningFinder from "../components/LearningFinder.jsx";
import Footer from "@/components/layout/Footer.jsx";
import { filterCourses } from "@/features/courses/utils/courseFilters.js";
import "../styles/HomePage.css";
import useScrollReveal from "@/hooks/useScrollReveal.js";

export default function HomePage({ onOpenAuth, onBrowseCourses, catalog = {}, session }) {
  const homeRef = useScrollReveal();
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("all");
  const [priceType, setPriceType] = useState("all");
  const courses = filterCourses(catalog.courses ?? [], { query, category, priceType });

  useEffect(() => {
    const section = document.getElementById(window.location.hash.slice(1));
    section?.scrollIntoView({ behavior: "instant" });
  }, []);

  function scrollToCourses() {
    document.getElementById("khoa-hoc")?.scrollIntoView({
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth",
      block: "start",
    });
  }

  function handleSectionLink(event) {
    if (
      event.defaultPrevented ||
      event.button !== 0 ||
      event.metaKey ||
      event.ctrlKey ||
      event.shiftKey ||
      event.altKey
    )
      return;
    const link = event.target.closest('a[href^="#"]');
    if (!link || link.hasAttribute("download") || link.target) return;
    const target = document.getElementById(link.hash.slice(1));
    if (!target) return;
    event.preventDefault();
    window.history.pushState(window.history.state, "", link.hash);
    target.scrollIntoView({
      behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches ? "auto" : "smooth",
      block: "start",
    });
    target.tabIndex = -1;
    target.focus({ preventScroll: true });
  }

  function resetFilters() {
    setQuery("");
    setCategory("all");
    setPriceType("all");
  }

  function applyFinder(choice) {
    setQuery("");
    setCategory(choice.category);
    setPriceType(choice.priceType);
    scrollToCourses();
  }

  return (
    <div className="home-page" id="trang-chu" ref={homeRef} onClick={handleSectionLink}>
      <a className="home-skip-link" href="#home-content">
        Đến nội dung chính
      </a>
      <Header
        session={session}
        onOpenAuth={onOpenAuth}
        query={query}
        onQueryChange={setQuery}
        onSearch={scrollToCourses}
      />
      <main id="home-content" tabIndex={-1}>
        <HomeHero
          catalog={catalog}
          signedIn={Boolean(session?.user)}
          onOpenRegister={() => onOpenAuth("register")}
        />
        <FeaturedCourses
          onBrowse={onBrowseCourses}
          courses={courses}
          categories={catalog.categories}
          error={catalog.error}
          loading={catalog.loading}
          query={query}
          category={category}
          priceType={priceType}
          onReset={resetFilters}
          onCategoryChange={setCategory}
          onPriceChange={setPriceType}
        />
        <LearningPillars onStart={session?.user ? onBrowseCourses : () => onOpenAuth("register")} />
        {catalog.categories?.length > 0 && (
          <LearningFinder onApply={applyFinder} categories={catalog.categories} />
        )}
      </main>
      <Footer
        onChooseCategory={(nextCategory) =>
          applyFinder({ category: nextCategory, priceType: "all" })
        }
      />
    </div>
  );
}
