import { normalizeSearch } from "../../../lib/search.js";

export function filterCourses(courses, { query = "", priceType = "all", category = "all" } = {}) {
  const search = normalizeSearch(query);
  return courses.filter((course) => {
    const matchesQuery =
      !search ||
      normalizeSearch(
        [course.title, course.description, course.audience].filter(Boolean).join(" "),
      ).includes(search);
    const matchesPrice =
      priceType === "all" || (priceType === "free" ? course.price === 0 : course.price > 0);
    return matchesQuery && matchesPrice && (category === "all" || category === course.category);
  });
}
