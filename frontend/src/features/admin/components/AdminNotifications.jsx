import { useState } from "react";
import { request } from "@/services/liveApi.js";
import { supportTopics } from "@/services/supportService.js";

const mailStates = {
  UNKNOWN: ["Chưa rõ kết quả gửi", ""],
  PENDING: ["Chờ gửi email", "status-pending"],
  SENDING: ["Đang gửi email", "status-pending"],
  RETRYING: ["Chờ gửi lại", "status-pending"],
  ACCEPTED: ["Máy chủ thư đã tiếp nhận", "status-success"],
  FAILED: ["Gửi email thất bại", "status-failed"],
};

function formatTime(value) {
  return new Date(value).toLocaleString("vi-VN", { dateStyle: "short", timeStyle: "short" });
}

function SupportCard({ item, token, notify, refresh, markRead }) {
  const [sending, setSending] = useState(false);
  const [label, tone] = mailStates[item.emailStatus] ?? mailStates.UNKNOWN;
  const canResend = item.emailStatus === "FAILED" || item.emailStatus === "UNKNOWN";

  async function resend() {
    if (sending) return;
    const warning =
      item.emailStatus === "UNKNOWN"
        ? "Email có thể đã được gửi. Bạn có chắc muốn gửi thêm một bản tới hộp thư hỗ trợ?"
        : "Gửi lại yêu cầu này tới hộp thư hỗ trợ?";
    if (!window.confirm(warning)) return;
    setSending(true);
    try {
      const result = await request(
        `/admin/support-requests/${item.id}/resend?expectedAttempts=${item.emailAttempts}`,
        { method: "POST", token },
      );
      notify(mailStates[result.emailStatus]?.[0] ?? "Đã cập nhật trạng thái gửi.");
    } catch (error) {
      notify(error.message);
    } finally {
      setSending(false);
      refresh();
    }
  }

  return (
    <article className="admin-panel admin-support-request">
      <div className="admin-panel-heading">
        <h3>{supportTopics[item.topic?.toLowerCase()] || item.topic}</h3>
        <span className="admin-status">{item.readAt ? "Đã đọc" : "Chưa đọc"}</span>
      </div>
      <p>
        <strong>{item.name}</strong> · {item.email}
      </p>
      <p className="admin-support-message">{item.message}</p>
      <div className="admin-support-delivery">
        <span className={`admin-status ${tone}`}>{label}</span>
        {item.emailLastAttemptAt && (
          <span>
            Lần gửi thứ {item.emailAttempts} · {formatTime(item.emailLastAttemptAt)}
          </span>
        )}
        {item.emailStatus === "RETRYING" && item.emailNextAttemptAt && (
          <span>Thử lại từ {formatTime(item.emailNextAttemptAt)}</span>
        )}
      </div>
      <div className="admin-actions">
        {!item.readAt && <button onClick={() => markRead(item.id)}>Đánh dấu đã đọc</button>}
        {canResend && (
          <button disabled={sending} onClick={resend}>
            {sending ? "Đang gửi…" : "Gửi lại email"}
          </button>
        )}
      </div>
    </article>
  );
}

export function AdminNotifications({ data, refresh, notify, token }) {
  async function markSupportRead(id) {
    try {
      await request(`/admin/support-requests/${id}/read`, { method: "PATCH", token });
      refresh();
    } catch (error) {
      notify(error.message);
    }
  }
  async function markNotificationRead(id) {
    try {
      await request(`/me/notifications/${id}/read`, { method: "PATCH", token });
      refresh();
    } catch (error) {
      notify(error.message);
    }
  }
  return (
    <>
      <h1>Thông báo và liên hệ hỗ trợ</h1>
      <div className="admin-panel-heading">
        <h2>Yêu cầu hỗ trợ</h2>
        <button onClick={refresh}>Làm mới</button>
      </div>
      {data.support.map((item) => (
        <SupportCard
          key={item.id}
          item={item}
          token={token}
          notify={notify}
          refresh={refresh}
          markRead={markSupportRead}
        />
      ))}
      {!data.support.length && <p>Chưa có yêu cầu hỗ trợ.</p>}
      <h2>Thông báo</h2>
      {data.notifications.map((item) => (
        <article className="admin-panel" key={item.id}>
          <div className="admin-panel-heading">
            <h3>{item.title}</h3>
            <span className="admin-status">{item.readAt ? "Đã đọc" : "Chưa đọc"}</span>
          </div>
          <p>{item.content}</p>
          {!item.readAt && (
            <button onClick={() => markNotificationRead(item.id)}>Đánh dấu đã đọc</button>
          )}
        </article>
      ))}
      {!data.notifications.length && <p>Chưa có thông báo.</p>}
    </>
  );
}
