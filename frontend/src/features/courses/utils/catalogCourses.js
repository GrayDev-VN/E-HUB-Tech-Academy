import { filterCourses } from "./courseFilters.js";

export const catalogCategories = [
  { id: "all", label: "Tất cả" },
  { id: "backend", label: "Backend" },
  { id: "cloud", label: "Cloud & DevOps" },
  { id: "ai", label: "AI & Dữ liệu" },
];
export const catalogSorts = [
  { value: "createdAt,desc", label: "Mới nhất" },
  { value: "title,asc", label: "Tên khóa học A–Z" },
  { value: "price,asc", label: "Học phí tăng dần" },
  { value: "price,desc", label: "Học phí giảm dần" },
];
export const CATALOG_PAGE_SIZE = 6;
export function readCatalogFilters(search, categories = catalogCategories) {
  const params = new URLSearchParams(search);
  const number = (key) => {
    const raw = params.get(key);
    if (!raw || !/^\d+$/.test(raw)) return "";
    const value = Number(raw);
    return Number.isSafeInteger(value) ? String(value) : "";
  };
  return {
    q: params.get("q") || "",
    categoryId: categories.some((c) => c.id === params.get("categoryId"))
      ? params.get("categoryId")
      : "all",
    priceType: ["FREE", "PAID"].includes(params.get("priceType")) ? params.get("priceType") : "all",
    minPrice: number("minPrice"),
    maxPrice: number("maxPrice"),
    page: Math.min(Number(number("page") || 0), 100000),
    sort: catalogSorts.some((s) => s.value === params.get("sort"))
      ? params.get("sort")
      : "createdAt,desc",
  };
}
export function selectCatalogCourses(courses, filters) {
  const matching = filterCourses(courses, {
    query: filters.q,
    category: filters.categoryId,
    priceType: filters.priceType.toLowerCase(),
  }).filter(
    (course) =>
      (filters.minPrice === "" || course.price >= Number(filters.minPrice)) &&
      (filters.maxPrice === "" || course.price <= Number(filters.maxPrice)),
  );
  matching.sort((a, b) => {
    if (filters.sort === "price,asc") return a.price - b.price;
    if (filters.sort === "price,desc") return b.price - a.price;
    if (filters.sort === "createdAt,desc") {
      const byDate = (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0);
      if (byDate) return byDate;
    }
    return a.title.localeCompare(b.title, "vi");
  });
  const totalPages = Math.ceil(matching.length / CATALOG_PAGE_SIZE);
  const page = Math.min(filters.page, Math.max(0, totalPages - 1));
  return {
    courses: matching.slice(page * CATALOG_PAGE_SIZE, (page + 1) * CATALOG_PAGE_SIZE),
    total: matching.length,
    totalPages,
    page,
  };
}
export function catalogUrl(filters) {
  const params = new URLSearchParams();
  for (const key of ["q", "categoryId", "priceType", "minPrice", "maxPrice", "page", "sort"]) {
    const value = filters[key];
    if (
      value !== undefined &&
      value !== "" &&
      value !== "all" &&
      !(key === "page" && Number(value) === 0)
    )
      params.set(key, String(value));
  }
  return `/courses${params.size ? `?${params}` : ""}`;
}
