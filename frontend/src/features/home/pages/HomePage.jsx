import { useState } from "react";
import Header from "@/components/layout/Header.jsx";
import HomeHero from "../components/HomeHero.jsx";
import LearningPillars from "../components/LearningPillars.jsx";
import FeaturedCourses from "../components/FeaturedCourses.jsx";
import LearningFinder from "../components/LearningFinder.jsx";
import LearnerReviews from "../components/LearnerReviews.jsx";
import Footer from "@/components/layout/Footer.jsx";
import { getFeaturedCourses } from "@/services/courseService.js";
import { filterCourses } from "@/features/courses/utils/courseFilters.js";
import "../styles/HomePage.css";
import useScrollReveal from "@/hooks/useScrollReveal.js";

const homeDemoCourses = getFeaturedCourses();

export default function HomePage({ onOpenAuth, onBrowseCourses }) {
  const homeRef = useScrollReveal();
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("all");
  const [priceType, setPriceType] = useState("all");
  const courses = filterCourses(homeDemoCourses, { query, category, priceType });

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
        onOpenAuth={onOpenAuth}
        query={query}
        onQueryChange={setQuery}
        onSearch={scrollToCourses}
      />
      <main id="home-content" tabIndex={-1}>
        <HomeHero onOpenRegister={() => onOpenAuth("register")} />
        <LearningPillars onOpenAuth={onOpenAuth} />
        <FeaturedCourses
          onBrowse={onBrowseCourses}
          courses={courses}
          query={query}
          category={category}
          priceType={priceType}
          onReset={resetFilters}
          onCategoryChange={setCategory}
          onPriceChange={setPriceType}
        />
        <LearningFinder onApply={applyFinder} />
        <LearnerReviews />
      </main>
      <Footer
        onOpenAuth={onOpenAuth}
        onChooseCategory={(nextCategory) =>
          applyFinder({ category: nextCategory, priceType: "all" })
        }
      />
    </div>
  );
}
