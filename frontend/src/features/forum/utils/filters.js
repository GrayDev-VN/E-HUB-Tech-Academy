import { normalizeSearch } from "../../../lib/search.js";

export function readForumFilters(search) {
  const p = new URLSearchParams(search);
  const n = Number(p.get("page") || 0);
  return {
    q: p.get("q") || "",
    topicId: p.get("topicId") || "all",
    tagId: p.get("tagId") || "all",
    sort: p.get("sort") === "oldest" ? "oldest" : "newest",
    page: Number.isSafeInteger(n) && n >= 0 ? n : 0,
  };
}

export function forumUrl(filters = {}) {
  const p = new URLSearchParams();
  for (const key of ["q", "topicId", "tagId", "sort", "page"]) {
    if (filters[key] && filters[key] !== "all" && !(key === "sort" && filters[key] === "newest"))
      p.set(key, String(filters[key]));
  }
  return `/forum${p.size ? `?${p}` : ""}`;
}

export function selectForumPosts(posts, filters, size = 3) {
  const q = normalizeSearch(filters.q || "");
  const matches = posts.filter(
    (p) =>
      (!q || normalizeSearch(`${p.title} ${p.content}`).includes(q)) &&
      (filters.topicId === "all" || p.topicId === filters.topicId) &&
      (filters.tagId === "all" || p.tagIds.includes(filters.tagId)),
  );
  matches.sort((a, b) =>
    filters.sort === "oldest"
      ? a.createdAt.localeCompare(b.createdAt)
      : b.createdAt.localeCompare(a.createdAt),
  );
  const totalPages = Math.ceil(matches.length / size);
  const page = Math.min(filters.page, Math.max(0, totalPages - 1));
  return {
    posts: matches.slice(page * size, (page + 1) * size),
    page,
    totalPages,
    total: matches.length,
  };
}
