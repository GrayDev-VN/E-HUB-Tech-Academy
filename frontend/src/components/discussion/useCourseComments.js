import { useEffect, useState } from "react";

async function request(base, path = "", method = "GET", body) {
  const response = await fetch(base + path, {
    method,
    headers: body ? { "Content-Type": "application/json" } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });
  const data = await response.json();
  if (!response.ok) throw new Error(data.message || "Không tải được bình luận");
  return data.result;
}
async function readPages(base, path) {
  const items = [];
  let page = 0,
    pages = 1;
  while (page < pages) {
    const result = await request(base, `${path}?page=${page}&size=100`);
    items.push(...result.items);
    pages = result.totalPages;
    page++;
  }
  return items;
}
async function loadComments(base, courseId) {
  const roots = await readPages(base, "");
  const children = await Promise.all(roots.map((root) => readPages(base, `/${root.id}/replies`)));
  return [...roots, ...children.flat()].map((item) => ({
    ...item,
    scope: "course",
    targetId: courseId,
    author: {
      ...item.author,
      name: item.author.displayName,
      initials: item.author.displayName?.slice(0, 2) || "?",
    },
  }));
}
export default function useCourseComments(courseId, enabled) {
  const [replies, setReplies] = useState([]);
  const [error, setError] = useState("");
  const base = `/api/v1/courses/${courseId}/comments`;
  useEffect(() => {
    let active = true;
    if (enabled)
      loadComments(base, courseId)
        .then((items) => {
          if (active) {
            setReplies(items);
            setError("");
          }
        })
        .catch((e) => {
          if (active) setError(e.message);
        });
    return () => {
      active = false;
    };
  }, [base, courseId, enabled]);
  async function mutate(path, method, body) {
    await request(base, path, method, body);
    setReplies(await loadComments(base, courseId));
    setError("");
  }
  return {
    replies,
    error,
    currentUser: { id: import.meta.env.VITE_LOCAL_LEARNER_ID },
    addReply: (_scope, _target, content, parentId) => mutate("", "POST", { content, parentId }),
    editReply: (id, content) => mutate(`/${id}`, "PATCH", { content }),
    deleteReply: (id) => mutate(`/${id}`, "DELETE"),
  };
}
