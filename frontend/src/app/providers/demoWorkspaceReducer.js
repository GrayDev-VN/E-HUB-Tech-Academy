import { getPreviewPosts, getPreviewReplies, getPreviewUser } from "../../services/forumService.js";
import { replyParent, removeReplyBranch } from "../../lib/discussion.js";
export function createInitialDemoState() {
  return {
    posts: getPreviewPosts(),
    replies: getPreviewReplies(),
    notes: [],
    reviews: [],
    currentUser: getPreviewUser(),
  };
}
export function demoWorkspaceReducer(state, action) {
  const ownsPost = (id) =>
    state.posts.some((post) => post.id === id && post.author.id === state.currentUser.id);
  const ownsReply = (id) =>
    state.replies.some((reply) => reply.id === id && reply.author.id === state.currentUser.id);
  switch (action.type) {
    case "post/create":
      return { ...state, posts: [{ ...action.post, author: state.currentUser }, ...state.posts] };
    case "post/update":
      return ownsPost(action.id)
        ? {
            ...state,
            posts: state.posts.map((post) =>
              post.id === action.id
                ? { ...post, ...action.values, updatedAt: action.updatedAt }
                : post,
            ),
          }
        : state;
    case "post/delete":
      return ownsPost(action.id)
        ? {
            ...state,
            posts: state.posts.filter((post) => post.id !== action.id),
            replies: state.replies.filter(
              (reply) => !(reply.scope === "forum" && reply.targetId === action.id),
            ),
          }
        : state;
    case "reply/create": {
      const reply = action.reply;
      if (reply.scope === "forum" && !state.posts.some((post) => post.id === reply.targetId))
        return state;
      const parentId = replyParent(
        state.replies.filter(
          (item) => item.scope === reply.scope && item.targetId === reply.targetId,
        ),
        reply.parentId,
      );
      return {
        ...state,
        replies: [...state.replies, { ...reply, parentId, author: state.currentUser }],
      };
    }
    case "reply/update":
      return ownsReply(action.id)
        ? {
            ...state,
            replies: state.replies.map((reply) =>
              reply.id === action.id
                ? { ...reply, content: action.content, updatedAt: action.updatedAt }
                : reply,
            ),
          }
        : state;
    case "reply/delete":
      return ownsReply(action.id)
        ? { ...state, replies: removeReplyBranch(state.replies, action.id) }
        : state;
    case "note/save":
      return {
        ...state,
        notes: state.notes.some((note) => note.id === action.note.id)
          ? state.notes.map((note) =>
              note.id === action.note.id
                ? {
                    ...note,
                    content: action.note.content,
                    timestampSeconds: action.note.timestampSeconds,
                  }
                : note,
            )
          : [action.note, ...state.notes],
      };
    case "note/delete":
      return { ...state, notes: state.notes.filter((note) => note.id !== action.id) };
    case "review/save":
      return {
        ...state,
        reviews: [
          ...state.reviews.filter((review) => review.courseId !== action.review.courseId),
          action.review,
        ],
      };
    case "review/delete":
      return {
        ...state,
        reviews: state.reviews.filter((review) => review.courseId !== action.courseId),
      };
    default:
      return state;
  }
}
