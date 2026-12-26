import { request } from "@/services/liveApi.js";

export const supportTopics = Object.freeze({
  course: "Tư vấn khóa học",
  account: "Tài khoản",
  learning: "Sự cố khi học",
  other: "Nội dung khác",
});

export async function submitSupportRequest(values) {
  const topic = String(values.topic || "").toUpperCase();
  if (!values.name?.trim() || !values.email?.trim() || !values.message?.trim()) {
    throw new Error("Vui lòng điền đầy đủ thông tin hỗ trợ.");
  }
  if (!Object.hasOwn(supportTopics, topic.toLowerCase())) throw new Error("Chủ đề hỗ trợ không hợp lệ.");
  return request("/support-requests", {
    method: "POST",
    body: { name: values.name.trim(), email: values.email.trim(), topic, message: values.message.trim() },
  });
}
