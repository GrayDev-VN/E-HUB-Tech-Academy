import { useEffect, useRef, useState } from "react";
import { Bot, Send } from "lucide-react";
import Dialog from "@/components/ui/Dialog.jsx";
import { chatbotEndpoint, sendChatMessage } from "@/services/chatbotService.js";
import "./ChatbotLauncher.css";

export default function ChatbotLauncher() {
  const [open, setOpen] = useState(false);
  const [draft, setDraft] = useState("");
  const [messages, setMessages] = useState([]);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const log = useRef(null);
  const activeRequest = useRef(null);

  useEffect(() => () => activeRequest.current?.abort(), []);
  useEffect(() => {
    const element = log.current;
    if (element) element.scrollTop = element.scrollHeight;
  }, [open, messages, pending, error]);

  async function submit(event) {
    event.preventDefault();
    const message = draft.trim();
    if (!message || activeRequest.current || !chatbotEndpoint) return;
    const controller = new AbortController();
    activeRequest.current = controller;
    setPending(true);
    setError("");
    try {
      const reply = await sendChatMessage(message, controller.signal);
      if (!controller.signal.aborted) {
        setMessages((previous) => [...previous, { message, reply }]);
        setDraft("");
      }
    } catch (failure) {
      if (!controller.signal.aborted) setError(failure.message || "Chưa kết nối được chatbot.");
    } finally {
      activeRequest.current = null;
      if (!controller.signal.aborted) setPending(false);
    }
  }

  return (
    <>
      <button type="button" className="support-launcher chatbot-launcher" aria-label="Chatbot E-HUB"
        aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen(true)}>
        <Bot size={24} aria-hidden="true" />
        <span aria-hidden="true">Chatbot E-HUB</span>
      </button>
      {open && (
        <Dialog label="Chatbot E-HUB" className="chatbot-dialog" onClose={() => setOpen(false)}>
          <section className="chatbot-panel">
            <h2 tabIndex={-1}>Chatbot E-HUB</h2>
            <div className="chatbot-log" role="log" aria-label="Cuộc trò chuyện" ref={log}>
              {!messages.length && (
                <p>{chatbotEndpoint ? "Bạn muốn hỏi gì về việc học trên E-HUB?" : "Chatbot chưa được kết nối."}</p>
              )}
              {messages.map(({ message, reply }, index) => (
                <div className="chatbot-exchange" key={index}>
                  <p className="chatbot-question"><strong>Bạn</strong>{message}</p>
                  <p className="chatbot-answer"><strong>E-HUB</strong>{reply}</p>
                </div>
              ))}
              {pending && <p role="status">Đang chờ phản hồi…</p>}
              {error && <p className="chatbot-error" role="alert">{error}</p>}
            </div>
            <form onSubmit={submit}>
              <label htmlFor="chatbot-message">Tin nhắn</label>
              <div className="chatbot-compose">
                <textarea id="chatbot-message" rows={2} maxLength={1500} value={draft}
                  onChange={(event) => setDraft(event.target.value)} disabled={!chatbotEndpoint || pending} />
                <button type="submit" aria-label="Gửi tin nhắn" disabled={!chatbotEndpoint || pending || !draft.trim()}>
                  <Send size={18} aria-hidden="true" />
                </button>
              </div>
            </form>
          </section>
        </Dialog>
      )}
    </>
  );
}
