import { useCallback, useMemo, useReducer } from "react";
import { createInitialDemoState, demoWorkspaceReducer } from "./demoWorkspaceReducer.js";
import { toPostPayload } from "../../features/forum/utils/validation.js";
const newId = () => `demo-${crypto.randomUUID()}`;
const now = () => new Date().toISOString();
export default function useDemoWorkspaceStore() {
  const [state, dispatch] = useReducer(demoWorkspaceReducer, undefined, createInitialDemoState);
  const savePost = useCallback(
    (values, id) => {
      const payload = toPostPayload(values);
      if (id) {
        if (!state.posts.some((post) => post.id === id && post.author.id === state.currentUser.id))
          return null;
        dispatch({ type: "post/update", id, values: payload, updatedAt: now() });
        return id;
      }
      const post = { ...payload, id: newId(), createdAt: now() };
      dispatch({ type: "post/create", post });
      return post.id;
    },
    [state.posts, state.currentUser.id],
  );
  const actions = useMemo(
    () => ({
      savePost,
      deletePost: (id) => dispatch({ type: "post/delete", id }),
      addReply: (scope, targetId, content, parentId) =>
        dispatch({
          type: "reply/create",
          reply: {
            id: newId(),
            scope,
            targetId,
            content: content.trim(),
            parentId,
            createdAt: now(),
          },
        }),
      editReply: (id, content) =>
        dispatch({ type: "reply/update", id, content: content.trim(), updatedAt: now() }),
      deleteReply: (id) => dispatch({ type: "reply/delete", id }),
      saveNote: (values, id) =>
        dispatch({
          type: "note/save",
          note: { ...values, id: id || newId(), content: values.content.trim() },
        }),
      deleteNote: (id) => dispatch({ type: "note/delete", id }),
      saveReview: (courseId, rating, content) =>
        dispatch({ type: "review/save", review: { courseId, rating, content: content.trim() } }),
      deleteReview: (courseId) => dispatch({ type: "review/delete", courseId }),
    }),
    [savePost],
  );
  return useMemo(() => ({ ...state, ...actions }), [state, actions]);
}
