import { useCallback, useEffect, useState } from "react";
import { listAll, request } from "@/services/liveApi.js";

const authorShape = (author) => {
  const name = author?.displayName || "Học viên";
  return {
    id: author?.id,
    name,
    initials: name
      .trim()
      .split(/\s+/)
      .slice(-2)
      .map((part) => part[0])
      .join("")
      .toUpperCase(),
    avatarUrl: author?.avatarUrl || "",
  };
};
const postShape = (post) => ({
  id: post.id,
  topicId: post.topic?.id,
  author: authorShape(post.author),
  title: post.title,
  content: post.content,
  tagIds: (post.tags || []).map((tag) => tag.id),
  createdAt: post.createdAt,
  updatedAt: post.updatedAt,
  replyCount: post.replyCount || 0,
});
const replyShape = (reply) => ({
  id: reply.id,
  scope: "forum",
  targetId: reply.postId,
  parentId: reply.parentId,
  author: authorShape(reply.author),
  content: reply.content,
  createdAt: reply.createdAt,
  updatedAt: reply.updatedAt,
});

export default function useForumWorkspace(base, session) {
  const [data, setData] = useState({
    posts: [],
    replies: [],
    topics: [],
    tags: [],
    loading: true,
    error: "",
  });
  const token = session?.token || "";
  const reloadPosts = useCallback(
    async (signal) => {
      if (!token) return;
      const options = { token, signal };
      try {
        const [topics, tags, posts] = await Promise.all([
          listAll("/forum/topics", options),
          listAll("/forum/tags", options),
          listAll("/forum/posts", options),
        ]);
        if (!signal?.aborted) {
          setData((previous) => ({
            ...previous,
            topics,
            tags,
            posts: posts.map(postShape),
            loading: false,
            error: "",
          }));
        }
      } catch (error) {
        if (!signal?.aborted) {
          setData((previous) => ({ ...previous, loading: false, error: error.message }));
        }
      }
    },
    [token],
  );

  useEffect(() => {
    if (!token) {
      setData({ posts: [], replies: [], topics: [], tags: [], loading: false, error: "" });
      return;
    }
    const controller = new AbortController();
    setData({ posts: [], replies: [], topics: [], tags: [], loading: true, error: "" });
    reloadPosts(controller.signal);
    return () => controller.abort();
  }, [token, reloadPosts]);

  const loadReplies = useCallback(
    async (postId) => {
      const roots = await listAll(`/forum/posts/${postId}/replies`, { token });
      const children = await Promise.all(
        roots.map((root) =>
          listAll(`/forum/posts/${postId}/replies/${root.id}/children`, { token }),
        ),
      );
      const mapped = [...roots, ...children.flat()].map(replyShape);
      setData((previous) => ({
        ...previous,
        replies: [...previous.replies.filter((reply) => reply.targetId !== postId), ...mapped],
      }));
      return mapped;
    },
    [token],
  );

  const savePost = useCallback(
    async (values, postId) => {
      const body = {
        title: values.title.trim(),
        content: values.content.trim(),
        topicId: values.topicId,
        tagIds: values.tagIds,
      };
      const saved = await request(postId ? `/forum/posts/${postId}` : "/forum/posts", {
        method: postId ? "PATCH" : "POST",
        token,
        body,
      });
      await reloadPosts();
      return saved.id;
    },
    [token, reloadPosts],
  );
  const deletePost = useCallback(
    async (postId) => {
      await request(`/forum/posts/${postId}`, { method: "DELETE", token });
      setData((previous) => ({
        ...previous,
        posts: previous.posts.filter((post) => post.id !== postId),
        replies: previous.replies.filter((reply) => reply.targetId !== postId),
      }));
    },
    [token],
  );
  const addReply = useCallback(
    async (scope, postId, content, parentId) => {
      if (scope !== "forum") return base.addReply(scope, postId, content, parentId);
      await request(`/forum/posts/${postId}/replies`, {
        method: "POST",
        token,
        body: { content: content.trim(), parentId: parentId || null },
      });
      return loadReplies(postId);
    },
    [base, token, loadReplies],
  );
  const editReply = useCallback(
    async (replyId, content) => {
      const reply = data.replies.find((item) => item.id === replyId && item.scope === "forum");
      if (!reply) return base.editReply(replyId, content);
      await request(`/forum/posts/${reply.targetId}/replies/${replyId}`, {
        method: "PATCH",
        token,
        body: { content: content.trim() },
      });
      return loadReplies(reply.targetId);
    },
    [base, data.replies, token, loadReplies],
  );
  const deleteReply = useCallback(
    async (replyId) => {
      const reply = data.replies.find((item) => item.id === replyId && item.scope === "forum");
      if (!reply) return base.deleteReply(replyId);
      await request(`/forum/posts/${reply.targetId}/replies/${replyId}`, {
        method: "DELETE",
        token,
      });
      return loadReplies(reply.targetId);
    },
    [base, data.replies, token, loadReplies],
  );

  return {
    ...base,
    posts: data.posts,
    replies: [...base.replies.filter((reply) => reply.scope !== "forum"), ...data.replies],
    topics: data.topics,
    tags: data.tags,
    loading: data.loading,
    error: data.error,
    currentUser: session?.user ? authorShape(session.user) : null,
    savePost,
    deletePost,
    addReply,
    editReply,
    deleteReply,
    loadReplies,
    retry: () => reloadPosts(),
  };
}
