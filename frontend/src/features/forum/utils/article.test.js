import test from "node:test";
import assert from "node:assert/strict";
import { forumArticle } from "./article.js";

test("replace a duplicate manual index, retain the introduction, quotes and references", () => {
  const { blocks, sections } = forumArticle(
    "Mở bài\n\n**Mục lục**\n1. Java\n2. API\n\n## 1. Java\n> Thử ngay\n## 2. API\n## Tài liệu tham khảo",
  );
  assert.deepEqual(
    blocks.map((b) => b.text),
    ["Mở bài", "1. Java", "Thử ngay", "2. API", "Tài liệu tham khảo"],
  );
  assert.deepEqual(
    sections.map((s) => s.title),
    ["Java", "API", "Tài liệu tham khảo"],
  );
  assert.deepEqual(
    sections.map((s) => s.id),
    blocks.filter((b) => b.type === "heading").map((b) => b.id),
  );
});
test("keep authored text that differs from the actual headings", () => {
  const { blocks } = forumArticle("**Mục lục**\n1. Bản ghi chú\n## 1. Bài tập");
  assert.equal(blocks.length, 3);
  assert.equal(forumArticle("Câu hỏi ngắn").sections.length, 0);
});
test("duplicate headings have distinct targets and examples inside fences are skipped", () => {
  const { sections } = forumArticle("# **Phần 1**\n```md\n## Code\n```\n### Phần 1");
  assert.deepEqual(sections, [
    { id: "muc-1", title: "Phần 1" },
    { id: "muc-2", title: "Phần 1" },
  ]);
});
