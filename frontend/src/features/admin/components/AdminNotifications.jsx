import { request } from "@/services/liveApi.js";
import { supportTopics } from "@/services/supportService.js";

export function AdminNotifications({ data, refresh, notify, token }) {
  async function markSupportRead(id) {
    try { await request(`/admin/support-requests/${id}/read`, { method: "PATCH", token }); refresh(); }
    catch (error) { notify(error.message); }
  }
  async function markNotificationRead(id) {
    try { await request(`/me/notifications/${id}/read`, { method: "PATCH", token }); refresh(); }
    catch (error) { notify(error.message); }
  }
  return <><h1>Thông báo và liên hệ hỗ trợ</h1><p className="admin-lead">Dữ liệu được tải trực tiếp từ backend.</p><h2>Yêu cầu hỗ trợ</h2>{data.support.map((item) => <article className="admin-panel admin-support-request" key={item.id}><div className="admin-panel-heading"><h3>{supportTopics[item.topic?.toLowerCase()] || item.topic}</h3><span className="admin-status">{item.readAt ? "Đã đọc" : "Chưa đọc"}</span></div><p><strong>{item.name}</strong> · {item.email}</p><p className="admin-support-message">{item.message}</p>{!item.readAt && <button onClick={() => markSupportRead(item.id)}>Đánh dấu đã đọc</button>}</article>)}{!data.support.length && <p>Chưa có yêu cầu hỗ trợ.</p>}<h2>Thông báo</h2>{data.notifications.map((item) => <article className="admin-panel" key={item.id}><div className="admin-panel-heading"><h3>{item.title}</h3><span className="admin-status">{item.readAt ? "Đã đọc" : "Chưa đọc"}</span></div><p>{item.content}</p>{!item.readAt && <button onClick={() => markNotificationRead(item.id)}>Đánh dấu đã đọc</button>}</article>)}{!data.notifications.length && <p>Chưa có thông báo.</p>}</>;
}
