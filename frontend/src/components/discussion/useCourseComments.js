import { useEffect, useState } from "react";
import { listAll, request } from "@/services/liveApi.js";

function toDiscussionReply(item, courseId) {
  return {
    ...item,
    scope: "course",
    targetId: courseId,
    author: {
      ...item.author,
      name: item.author.displayName,
      initials: item.author.displayName?.slice(0, 2) || "?",
    },
  };
}
export default function useCourseComments(courseId, enabled, session) {
  const [result, setResult] = useState(null);
  const base = `/courses/${courseId}/comments`;
  useEffect(() => {
    if (!enabled) return;
    const controller = new AbortController();
    const options = { signal: controller.signal };
    async function load() {
      try {
        const roots = await listAll(base, options);
        const children = await Promise.all(
          roots.map((root) => listAll(`${base}/${root.id}/replies`, options)),
        );
        if (!options.signal.aborted) {
          setResult({
            courseId,
            replies: [...roots, ...children.flat()].map((item) =>
              toDiscussionReply(item, courseId),
            ),
          });
        }
      } catch (error) {
        if (!options.signal.aborted) setResult({ courseId, replies: [], error: error.message });
      }
    }
    void load();
    return () => controller.abort();
  }, [base, courseId, enabled]);
  const current = result?.courseId === courseId ? result : null;
  const currentUser = ["LEARNER", "ADMIN"].includes(session?.user?.role) ? session.user : null;
  const mutate = (path, method, body) =>
    request(base + path, { method, token: session?.token, body });
  function updateReplies(update) {
    setResult((previous) => ({
      courseId,
      replies: update(previous?.courseId === courseId ? previous.replies : []),
    }));
  }
  return {
    replies: current?.replies ?? [],
    error: current?.error,
    loading: enabled && !current,
    currentUser,
    async addReply(_scope, _target, content, parentId) {
      const reply = toDiscussionReply(await mutate("", "POST", { content, parentId }), courseId);
      updateReplies((items) => (parentId ? [...items, reply] : [reply, ...items]));
    },
    async editReply(id, content) {
      const reply = toDiscussionReply(await mutate(`/${id}`, "PATCH", { content }), courseId);
      updateReplies((items) => items.map((item) => (item.id === id ? reply : item)));
    },
    async deleteReply(id) {
      await mutate(`/${id}`, "DELETE");
      updateReplies((items) => items.filter((item) => item.id !== id && item.parentId !== id));
    },
  };
}
