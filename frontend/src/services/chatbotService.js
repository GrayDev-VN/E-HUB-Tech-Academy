export const chatbotEndpoint = import.meta.env.VITE_CHATBOT_API_URL?.trim();

export async function sendChatMessage(message, signal) {
  const response = await fetch(chatbotEndpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    credentials: "omit",
    cache: "no-store",
    body: JSON.stringify({ message }),
    signal,
  });
  if (!response.ok) throw new Error("Chatbot chưa trả lời được. Vui lòng thử lại.");
  const data = await response.json().catch(() => null);
  if (typeof data?.reply !== "string" || !data.reply.trim()) {
    throw new Error("Phản hồi từ chatbot chưa đúng định dạng.");
  }
  return data.reply.trim();
}
