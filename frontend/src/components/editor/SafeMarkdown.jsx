import { useState } from "react";
import { Check, Copy } from "lucide-react";
import { markdownBlocks } from "@/lib/markdown.js";
function inline(text) {
  return text
    .split(/(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)/g)
    .map((part, index) =>
      /^\*\*[^*]+\*\*$/.test(part) ? (
        <strong key={index}>{part.slice(2, -2)}</strong>
      ) : /^`[^`]+`$/.test(part) ? (
        <code key={index}>{part.slice(1, -1)}</code>
      ) : /^\*[^*]+\*$/.test(part) ? (
        <em key={index}>{part.slice(1, -1)}</em>
      ) : (
        part
      ),
    );
}
function CodeBlock({ text, language }) {
  const [feedback, setFeedback] = useState("");
  async function copy() {
    try {
      await navigator.clipboard.writeText(text);
      setFeedback("Đã sao chép");
    } catch {
      setFeedback("Chưa sao chép được");
    }
  }
  return (
    <div className="workspace-code">
      <div>
        <span>{language || "Code / log"}</span>
        <button type="button" onClick={copy}>
          {feedback === "Đã sao chép" ? <Check size={13} /> : <Copy size={13} />}
          <span>{feedback || "Sao chép"}</span>
        </button>
      </div>
      <pre>
        <code>{text}</code>
      </pre>
      <span className="workspace-sr-only" role="status">
        {feedback}
      </span>
    </div>
  );
}
export default function SafeMarkdown({ content, blocks = markdownBlocks(content || "") }) {
  return (
    <div className="workspace-markdown">
      {blocks.map((block, index) =>
        block.type === "code" ? (
          <CodeBlock key={index} {...block} />
        ) : block.type === "heading" ? (
          block.id ? (
            <h2 id={block.id} tabIndex={-1} key={index}>
              {inline(block.text)}
            </h2>
          ) : (
            <h3 key={index}>{inline(block.text)}</h3>
          )
        ) : block.type === "list" ? (
          <p className="workspace-markdown-list" key={index}>
            • {inline(block.text)}
          </p>
        ) : block.type === "quote" ? (
          <blockquote key={index}>{inline(block.text)}</blockquote>
        ) : (
          <p key={index}>{inline(block.text)}</p>
        ),
      )}
    </div>
  );
}
