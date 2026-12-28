import { Users, BookOpen, GraduationCap, ShoppingBag, Wallet } from "lucide-react";
import { formatAdminMoney } from "@/services/adminService.js";

const dateFormat = new Intl.DateTimeFormat("vi-VN", { timeZone: "UTC" });

const cards = [
  ["Người dùng", (data) => data.counts.users.toLocaleString("vi-VN"), Users],
  ["Khóa học", (data) => data.counts.courses.toLocaleString("vi-VN"), BookOpen],
  ["Lượt ghi danh", (data) => data.counts.enrollments.toLocaleString("vi-VN"), GraduationCap],
  ["Đơn hàng", (data) => data.counts.orders.toLocaleString("vi-VN"), ShoppingBag],
  ["Doanh thu ròng", (data) => formatAdminMoney(data.revenue.net), Wallet],
];

function ActivityChart({ title, values, field }) {
  const peak = Math.max(1, ...values.map((point) => point[field]));
  return (
    <article className="admin-panel ov-chart-card">
      <h2>{title}</h2>
      {values.length ? (
        <>
          <div className="ov-chart" role="img" aria-label={`${title}, ${values.length} ngày`}>
            {values.map((point) => (
              <span
                key={point.date}
                className="ov-chart-bar"
                style={{
                  height: point[field] ? `${Math.max(3, (point[field] / peak) * 100)}%` : "0%",
                }}
                title={`${dateFormat.format(new Date(`${point.date}T00:00:00Z`))}: ${point[field]}`}
              />
            ))}
          </div>
          <div className="ov-chart-labels">
            <span>{values[0].date}</span>
            <span>{values.at(-1).date}</span>
          </div>
        </>
      ) : (
        <p className="admin-muted">Chưa có dữ liệu trong khoảng thời gian này.</p>
      )}
    </article>
  );
}

export default function AdminDashboard({ data }) {
  if (!data) return <p role="status">Chưa tải được dữ liệu tổng quan.</p>;
  return (
    <section className="overview">
      <header className="ov-heading ov-title">
        <div>
          <h1>Tổng quan học viện</h1>
          <p>
            {dateFormat.format(new Date(data.period.from))} –{" "}
            {dateFormat.format(new Date(Date.parse(data.period.to) - 1))} · UTC
          </p>
        </div>
        <a className="admin-button primary" href="/admin/courses/new">
          Tạo khóa học
        </a>
      </header>
      <div className="ov-kpis" aria-label="Chỉ số học viện">
        {cards.map(([label, value, Icon]) => (
          <article className="admin-panel" key={label}>
            <span>
              <Icon size={18} /> {label}
            </span>
            <strong>{value(data)}</strong>
          </article>
        ))}
      </div>
      <section className="ov-chart-grid" aria-label="Biểu đồ hoạt động">
        <ActivityChart title="Tài khoản đăng ký mới" values={data.activity || []} field="users" />
        <ActivityChart title="Lượt ghi danh mới" values={data.activity || []} field="enrollments" />
      </section>
      <section className="admin-panel">
        <h2>Hoạt động học tập</h2>
        <p>
          {data.counts.activeEnrollments.toLocaleString("vi-VN")} lượt ghi danh trong kỳ đang hoạt
          động.
        </p>
        <p>
          Doanh thu gộp: {formatAdminMoney(data.revenue.gross)} · Hoàn tiền thành công:{" "}
          {formatAdminMoney(data.revenue.refund)}
        </p>
      </section>
    </section>
  );
}
