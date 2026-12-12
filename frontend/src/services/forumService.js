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
