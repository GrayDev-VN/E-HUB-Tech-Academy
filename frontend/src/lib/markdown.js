export function markdownBlocks(source) {
  const lines = source.replace(/\r\n/g, "\n").split("\n");
  const blocks = [];
  let code = null;
  for (const line of lines) {
    if (line.startsWith("```")) {
      if (code) {
        blocks.push({ type: "code", language: code.language, text: code.lines.join("\n") });
        code = null;
      } else code = { language: line.slice(3).trim(), lines: [] };
    } else if (code) code.lines.push(line);
    else if (!line.trim()) continue;
    else if (/^#{1,3} /.test(line))
      blocks.push({ type: "heading", text: line.replace(/^#{1,3} /, "") });
    else if (/^[-*] /.test(line)) blocks.push({ type: "list", text: line.slice(2) });
    else if (line.startsWith("> ")) blocks.push({ type: "quote", text: line.slice(2) });
    else blocks.push({ type: "paragraph", text: line });
  }
  if (code) blocks.push({ type: "code", language: code.language, text: code.lines.join("\n") });
  return blocks;
}
