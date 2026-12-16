import test from "node:test";
import assert from "node:assert/strict";
import { readForumPostPage } from "./forumService.js";
import { isEdited } from "../lib/dateTime.js";

test("new API posts and replies are not marked edited until updatedAt advances", () => {
  const created = "2026-12-16T05:58:56.398232Z";
  assert.equal(isEdited(created, created), false);
  assert.equal(isEdited(created, null), false);
  assert.equal(isEdited(created, "2026-12-16T05:59:00Z"), true);
});

test("live forum recovers a stale page after posts are deleted", async (t) => {
  const requests = [];
  t.mock.method(globalThis, "fetch", async (url) => {
    requests.push(url);
    return {
      ok: true,
      json: async () => ({
        result:
          requests.length === 1
            ? { items: [], page: 9, totalPages: 2 }
            : { items: [{ id: "last-post" }], page: 1, totalPages: 2 },
      }),
    };
  });
  const result = await readForumPostPage(new URLSearchParams({ page: "9", q: "Java", size: "3" }));
  assert.equal(result.page, 1);
  assert.equal(result.items[0].id, "last-post");
  assert.equal(new URL(requests[1], "http://localhost").searchParams.get("q"), "Java");
  assert.equal(new URL(requests[1], "http://localhost").searchParams.get("page"), "1");
});

test("live forum does not refetch a valid empty first page", async (t) => {
  const mock = t.mock.method(globalThis, "fetch", async () => ({
    ok: true,
    json: async () => ({ result: { items: [], page: 0, totalPages: 0 } }),
  }));
  assert.deepEqual((await readForumPostPage("page=0")).items, []);
  assert.equal(mock.mock.callCount(), 1);
});
