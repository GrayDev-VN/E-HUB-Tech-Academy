import { markdownBlocks } from "../../../lib/markdown.js";

// Older posts begin with a hand-written index. Hide only an exact copy of the headings.
function removeRepeatedIndex(blocks) {
  const start = blocks.findIndex(
    (block) => block.type === "paragraph" && block.text.trim() === "**Mục lục**",
  );
  if (start < 0) return blocks;
  const headings = blocks.filter((block) => block.type === "heading");
  const end = blocks.indexOf(headings[0]);
  const entries = blocks.slice(start + 1, end);
  if (end <= start || !entries.length || entries.length > headings.length) return blocks;
  const matches = entries.every(
    (block, i) =>
      block.type === "paragraph" &&
      /^\d+\.\s/.test(block.text.trim()) &&
      block.text.trim() === headings[i].text.trim(),
  );
  return matches ? [...blocks.slice(0, start), ...blocks.slice(end)] : blocks;
}

export function forumArticle(content) {
  const sections = [];
  const blocks = removeRepeatedIndex(markdownBlocks(content)).map((block) => {
    if (block.type !== "heading" || !block.text.trim()) return block;
    const id = "muc-" + (sections.length + 1);
    const title = block.text
      .trim()
      .replace(/^\d+[.)]\s+/, "")
      .replace(/[`*]/g, "");
    sections.push({ id, title: title || block.text });
    return { ...block, id };
  });
  return { blocks, sections };
}
