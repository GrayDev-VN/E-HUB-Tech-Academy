import test from "node:test";
import assert from "node:assert/strict";
import { forumPostUrl, learningUrl, readWorkspaceRoute } from "../../../lib/routes.js";
import { readForumFilters, forumUrl, selectForumPosts } from "./filters.js";
import { validatePost, toPostPayload } from "./validation.js";
import { replyParent, removeReplyBranch } from "../../../lib/discussion.js";
import { timestampLabel } from "../../../lib/dateTime.js";
import { validateContent } from "../../../lib/validation.js";
import { markdownBlocks } from "../../../lib/markdown.js";

test("workspace routes distinguish compose, edit, discussion and flat video URLs", () => {
  assert.deepEqual(readWorkspaceRoute("/forum/new"), { view: "forum-compose" });
  assert.deepEqual(readWorkspaceRoute(`${forumPostUrl("id with space")}/edit`), {
    view: "forum-edit",
    id: "id with space",
  });
  assert.deepEqual(readWorkspaceRoute(forumPostUrl("demo-kafka")), {
    view: "forum-detail",
    id: "demo-kafka",
  });
  const url = new URL(learningUrl("demo-java", "video 1"), "http://localhost");
  assert.deepEqual(readWorkspaceRoute(url.pathname), { view: "learn", id: "demo-java" });
  assert.equal(url.searchParams.get("video"), "video 1");
  for (const path of [
    "/forum/posts/%ZZ",
    "/learn/%2F",
    "/learn/demo-java/edit",
    "/forum/posts/id/extra",
  ])
    assert.equal(readWorkspaceRoute(path), null);
});
test("forum combines accent-insensitive search, topic, tag and stable pagination", () => {
  const posts = Array.from({ length: 7 }, (_, index) => ({
    id: String(index),
    title: "Cấu hình Kafka",
    content: "Dữ liệu",
    topicId: index % 2 ? "qa" : "debug",
    tagIds: ["kafka"],
    createdAt: `2026-12-0${index + 1}`,
  }));
  const filters = readForumFilters("?q=cau+hinh&topicId=debug&tagId=kafka&page=9");
  const result = selectForumPosts(posts, filters);
  assert.equal(result.total, 4);
  assert.equal(result.page, 1);
  assert.deepEqual(
    result.posts.map((p) => p.id),
    ["0"],
  );
  assert.equal(posts[0].id, "0");
  assert.equal(readForumFilters("?page=-9").page, 0);
  assert.equal(readForumFilters("?page=NaN").page, 0);
  assert.deepEqual(readForumFilters(forumUrl(filters).split("?")[1]), filters);
});
test("post validation rejects blank content, invalid taxonomy and too many tags", () => {
  const topics = [{ id: "qa" }];
  const tags = Array.from({ length: 6 }, (_, i) => ({ id: String(i) }));
  const values = {
    title: "  Tiêu đề câu hỏi hợp lệ  ",
    content: "  Nội dung mô tả bối cảnh và điều đã thử rõ ràng.  ",
    topicId: "qa",
    tagIds: ["0"],
  };
  assert.deepEqual(validatePost(values, topics, tags), {});
  assert.ok(
    validatePost(
      { ...values, title: "  ", content: "  ", topicId: "bad", tagIds: tags.map((t) => t.id) },
      topics,
      tags,
    ).title,
  );
  assert.ok(validatePost({ ...values, tagIds: ["not-an-admin-tag"] }, topics, tags).tagIds);
  const payload = toPostPayload({ ...values, userId: "forged", role: "ADMIN", tagIds: ["0", "0"] });
  assert.deepEqual(Object.keys(payload), ["title", "content", "topicId", "tagIds"]);
  assert.equal(payload.title, values.title.trim());
  assert.deepEqual(payload.tagIds, ["0"]);
});
test("replies stay one level deep and deleting a root removes its branch", () => {
  const replies = [
    { id: "root", parentId: null },
    { id: "child", parentId: "root" },
    { id: "other", parentId: null },
  ];
  assert.equal(replyParent(replies, "child"), "root");
  assert.equal(replyParent(replies, "missing"), null);
  assert.deepEqual(
    removeReplyBranch(replies, "root").map((r) => r.id),
    ["other"],
  );
  assert.equal(replies.length, 3);
  assert.equal(timestampLabel(65.9), "01:05");
  assert.ok(validateContent("  "));
  assert.ok(validateContent("abcd", 3));
});
test("Markdown separates code from text and keeps raw HTML as inert text", () => {
  const input =
    "## Heading\n\n```js\n<script>alert(1)</script>\n```\n- item\n> quote\n<img src=x onerror=alert(1)>";
  const blocks = markdownBlocks(input);
  assert.equal(blocks[0].type, "heading");
  assert.deepEqual(blocks[1], { type: "code", language: "js", text: "<script>alert(1)</script>" });
  assert.equal(blocks.at(-1).text, "<img src=x onerror=alert(1)>");
  assert.equal(blocks.at(-1).type, "paragraph");
  assert.equal(markdownBlocks("```\nunclosed")[0].text, "unclosed");
});
