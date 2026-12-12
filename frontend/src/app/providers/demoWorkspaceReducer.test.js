import test from "node:test";
import assert from "node:assert/strict";
import { createInitialDemoState, demoWorkspaceReducer as reduce } from "./demoWorkspaceReducer.js";
test("post ownership is enforced and deleting a post removes all of its replies", () => {
  let state = createInitialDemoState();
  assert.equal(reduce(state, { type: "post/delete", id: "demo-kafka" }), state);
  state = reduce(state, {
    type: "post/create",
    post: { id: "test-post", title: "Title", tagIds: [] },
  });
  state = reduce(state, {
    type: "reply/create",
    reply: { id: "r1", scope: "forum", targetId: "test-post", content: "root" },
  });
  state = reduce(state, {
    type: "reply/create",
    reply: { id: "r2", scope: "forum", targetId: "test-post", content: "child", parentId: "r1" },
  });
  state = reduce(state, {
    type: "post/update",
    id: "test-post",
    values: { title: "Updated" },
    updatedAt: "now",
  });
  assert.equal(state.posts[0].title, "Updated");
  state = reduce(state, { type: "post/delete", id: "test-post" });
  assert.ok(!state.posts.some((post) => post.id === "test-post"));
  assert.ok(!state.replies.some((reply) => reply.targetId === "test-post"));
});
test("reply-to-reply stays one level deep and deletes the branch immutably", () => {
  let state = createInitialDemoState();
  const initial = state;
  for (const reply of [{ id: "a" }, { id: "b", parentId: "a" }, { id: "c", parentId: "b" }])
    state = reduce(state, {
      type: "reply/create",
      reply: { ...reply, scope: "course", targetId: "demo-java", content: "Text" },
    });
  assert.equal(state.replies.find((reply) => reply.id === "c").parentId, "a");
  state = reduce(state, { type: "reply/delete", id: "a" });
  assert.ok(!state.replies.some((reply) => ["a", "b", "c"].includes(reply.id)));
  assert.ok(!initial.replies.some((reply) => reply.id === "a"));
});
test("note edits preserve the video identity and reviews upsert per course", () => {
  let state = createInitialDemoState();
  state = reduce(state, {
    type: "note/save",
    note: {
      id: "note",
      courseId: "java",
      videoId: "video-1",
      content: "First",
      timestampSeconds: 1,
    },
  });
  state = reduce(state, {
    type: "note/save",
    note: {
      id: "note",
      courseId: "other",
      videoId: "other",
      content: "Edited",
      timestampSeconds: 65,
    },
  });
  assert.equal(state.notes[0].videoId, "video-1");
  assert.equal(state.notes[0].timestampSeconds, 65);
  for (const rating of [5, 3])
    state = reduce(state, {
      type: "review/save",
      review: { courseId: "java", rating, content: "Review" },
    });
  assert.equal(state.reviews.length, 1);
  assert.equal(state.reviews[0].rating, 3);
  state = reduce(state, { type: "note/delete", id: "note" });
  state = reduce(state, { type: "review/delete", courseId: "java" });
  assert.equal(state.notes.length, 0);
  assert.equal(state.reviews.length, 0);
});
