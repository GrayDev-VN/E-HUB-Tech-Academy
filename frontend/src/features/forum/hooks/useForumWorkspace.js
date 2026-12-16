import { useEffect, useState } from "react";
import {
  forumRequest,
  readForumPostPage,
  readForumPages,
  normalizeForumPost,
  normalizeForumReply,
} from "@/services/forumService.js";
import { toPostPayload } from "../utils/validation.js";
import { readForumFilters } from "../utils/filters.js";

export default function useForumWorkspace(route, search, demo) {
  const live = import.meta.env.VITE_FORUM_API_ENABLED === "true" && route.name.startsWith("forum");
  const key = `${route.name}/${route.id || ""}/${search || ""}`;
  const [state, setState] = useState({
    key: "",
    posts: [],
    replies: [],
    topics: [],
    tags: [],
    error: "",
  });
  useEffect(() => {
    let active = true;
    async function load() {
      const [topics, tags] = await Promise.all([
        readForumPages("/topics"),
        readForumPages("/tags"),
      ]);
      let posts = [],
        replies = [],
        postPage;
      if (route.name === "forum") {
        const filters = readForumFilters(search);
        const query = new URLSearchParams({
          page: String(filters.page),
          size: "3",
          sort: filters.sort === "oldest" ? "createdAt,asc" : "createdAt,desc",
        });
        for (const field of ["q", "topicId", "tagId"])
          if (filters[field] && filters[field] !== "all") query.set(field, filters[field]);
        const data = await readForumPostPage(query);
        posts = data.items.map(normalizeForumPost);
        postPage = {
          posts,
          page: data.page,
          total: data.totalElements,
          totalPages: data.totalPages,
        };
      } else if (route.id) {
        posts = [normalizeForumPost(await forumRequest("/posts/" + route.id))];
        replies = (await readForumPages("/posts/" + route.id + "/replies")).map(
          normalizeForumReply,
        );
      }
      return { key, topics, tags, posts, replies, postPage, error: "" };
    }
    if (live)
      load()
        .then((data) => {
          if (active) setState(data);
        })
        .catch((e) => {
          if (active)
            setState({ key, posts: [], replies: [], topics: [], tags: [], error: e.message });
        });
    return () => {
      active = false;
    };
  }, [key, live, route.name, route.id, search]);
  async function reloadReplies(postId) {
    const replies = (await readForumPages("/posts/" + postId + "/replies")).map(
      normalizeForumReply,
    );
    setState((previous) => ({ ...previous, replies }));
  }
  return !live
    ? demo
    : {
        ...state,
        live: true,
        loading: state.key !== key,
        currentUser: {
          ...demo.currentUser,
          id: import.meta.env.VITE_LOCAL_LEARNER_ID || demo.currentUser.id,
        },
        savePost: async (values, id) => {
          const result = await forumRequest(
            "/posts" + (id ? "/" + id : ""),
            id ? "PATCH" : "POST",
            toPostPayload(values),
          );
          return result.id;
        },
        deletePost: (id) => forumRequest("/posts/" + id, "DELETE"),
        addReply: async (_scope, postId, content, parentId) => {
          await forumRequest("/posts/" + postId + "/replies", "POST", {
            content: content.trim(),
            parentId,
          });
          await reloadReplies(postId);
        },
        editReply: async (id, content) => {
          await forumRequest("/posts/" + route.id + "/replies/" + id, "PATCH", {
            content: content.trim(),
          });
          await reloadReplies(route.id);
        },
        deleteReply: async (id) => {
          await forumRequest("/posts/" + route.id + "/replies/" + id, "DELETE");
          await reloadReplies(route.id);
        },
      };
}
