import { forumTopics, forumTags, forumDemoPosts, forumDemoReplies } from "../mocks/forum.js";
import { DEMO_USER } from "../mocks/user.js";

// Local preview adapter. Real authorization and API persistence are not implemented.
export function getForumTopics() {
  return [...forumTopics];
}
export function getForumTags() {
  return [...forumTags];
}
export function getPreviewPosts() {
  return [...forumDemoPosts];
}
export function getPreviewReplies() {
  return [...forumDemoReplies];
}
export function getPreviewUser() {
  return DEMO_USER;
}

export async function forumRequest(path, method = "GET", body) {
  const response = await fetch("/api/v1/forum" + path, {
    method,
    headers: body ? { "Content-Type": "application/json" } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });
  const data = await response.json();
  if (!response.ok) throw new Error(data.message || "Không tải được diễn đàn");
  return data.result;
}
export async function readForumPages(path) {
  const items = [];
  let page = 0,
    totalPages = 1;
  while (page < totalPages) {
    const result = await forumRequest(path + "?page=" + page + "&size=100");
    items.push(...result.items);
    totalPages = result.totalPages;
    page++;
  }
  return items;
}
function author(value) {
  return { ...value, name: value.displayName, initials: value.displayName?.slice(0, 2) || "?" };
}
export function normalizeForumPost(post) {
  return {
    ...post,
    topicId: post.topic.id,
    tagIds: post.tags.map((t) => t.id),
    author: author(post.author),
  };
}
export function normalizeForumReply(reply) {
  return { ...reply, scope: "forum", targetId: reply.postId, author: author(reply.author) };
}

export async function readForumPostPage(params) {
  const query = new URLSearchParams(params);
  let data = await forumRequest("/posts?" + query);
  const lastPage = Math.max(0, data.totalPages - 1);
  if (data.page > lastPage) {
    query.set("page", String(lastPage));
    data = await forumRequest("/posts?" + query);
  }
  return data;
}
