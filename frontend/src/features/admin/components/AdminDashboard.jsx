import { useState } from "react";
import {
  ArrowUpRight,
  BookOpen,
  CalendarDays,
  ChevronDown,
  GraduationCap,
  Plus,
  RotateCcw,
  ShoppingBag,
  Users,
  Wallet,
  ArrowDownLeft,
} from "lucide-react";
import { formatAdminMoney } from "@/services/adminService.js";
import ActivityChart from "./ActivityChart.jsx";

const dateFormat = new Intl.DateTimeFormat("vi-VN", {
  timeZone: "UTC",
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
});
const number = (value) => value.toLocaleString("vi-VN");
const metrics = [
  ["users", "Tài khoản mới", Users, "#245de0"],
  ["courses", "Khóa học mới", BookOpen, "#7353d6"],
  ["enrollments", "Lượt đăng ký học", GraduationCap, "#00867c"],
  ["orders", "Đơn hàng", ShoppingBag, "#bd6917"],
];

function MetricCard({ metric, counts }) {
  const [key, label, Icon, color] = metric;
  return (
    <article className="ov-card ov-metric" style={{ "--accent": color }}>
      <h2>
        <span>
          <Icon size={19} />
        </span>
        {label}
      </h2>
      <strong>{number(counts[key])}</strong>
    </article>
  );
}

function Revenue({ revenue }) {
  return (
    <article className="ov-card ov-finance">
      <div className="ov-balance">
        <svg
          className="ov-wave"
          aria-hidden="true"
          viewBox="0 0 400 180"
          preserveAspectRatio="none"
        >
          {Array.from({ length: 22 }, (_, i) => (
            <path
              key={i}
              d={`M-10 ${135 + i * 4} C165 ${98 + i * 6} 238 ${260 - i * 7} 420 ${8 + i * 6}`}
            />
          ))}
        </svg>
        <h2>
          <Wallet size={19} /> Doanh thu ròng
        </h2>
        <strong>{formatAdminMoney(revenue.net)}</strong>
      </div>
      <div className="ov-money">
        <div>
          <ArrowDownLeft size={17} />
          Doanh thu gộp<strong>{formatAdminMoney(revenue.gross)}</strong>
        </div>
        <div>
          <RotateCcw size={16} />
          Đã hoàn tiền<strong>{formatAdminMoney(revenue.refund)}</strong>
        </div>
        <a href="/admin/orders">
          Xem đơn hàng <ArrowUpRight size={17} />
        </a>
      </div>
    </article>
  );
}

function DailyActivity({ activity }) {
  const [all, setAll] = useState(false);
  const days = activity.filter((day) => metrics.some(([key]) => day[key] > 0)).reverse();
  return (
    <section className="ov-card ov-daily">
      <div className="ov-row">
        <h2>Hoạt động theo ngày</h2>
        {days.length > 5 && (
          <button aria-expanded={all} onClick={() => setAll(!all)}>
            {all ? "Thu gọn" : `Xem tất cả (${days.length})`}
          </button>
        )}
      </div>
      {days.length ? (
        <table aria-label="Các ngày có hoạt động trong kỳ">
          <thead>
            <tr>
              <th scope="col">Ngày</th>
              {metrics.map(([key, label]) => (
                <th key={key} scope="col">
                  {label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {(all ? days : days.slice(0, 5)).map((day) => (
              <tr key={day.date}>
                <td>
                  <time dateTime={day.date}>{dateFormat.format(new Date(day.date))}</time>
                </td>
                {metrics.map(([key, label, , color]) => (
                  <td key={key} data-label={label}>
                    {day[key] ? <b style={{ "--accent": color }}>{number(day[key])}</b> : "0"}
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <p className="ov-empty">Chưa có hoạt động trong khoảng thời gian này.</p>
      )}
    </section>
  );
}

export default function AdminDashboard({ data, days, onDaysChange, pending }) {
  if (!data) return <p role="status">Chưa tải được dữ liệu tổng quan.</p>;
  const { period, activity = [], counts, revenue } = data;
  return (
    <section className="overview" aria-busy={pending}>
      <header className="ov-row ov-title">
        <div>
          <h1>Tổng quan học viện</h1>
          <p role="status">
            {pending
              ? "Đang cập nhật số liệu…"
              : `${dateFormat.format(new Date(period.from))} – ${dateFormat.format(new Date(Date.parse(period.to) - 1))} · UTC`}
          </p>
        </div>
        <div className="ov-tools">
          <label>
            <CalendarDays size={17} />
            <select
              aria-label="Khoảng thời gian thống kê"
              value={days}
              onChange={(e) => onDaysChange(Number(e.target.value))}
            >
              {[7, 30, 90].map((n) => (
                <option value={n} key={n}>
                  {n} ngày qua
                </option>
              ))}
            </select>
            <ChevronDown size={15} />
          </label>
          <a className="admin-button primary" href="/admin/courses/new">
            <Plus size={17} /> Tạo khóa học
          </a>
        </div>
      </header>
      <section className="ov-kpis" aria-label="Chỉ số học viện trong kỳ">
        {metrics.map((metric) => (
          <MetricCard key={metric[0]} metric={metric} counts={counts} />
        ))}
      </section>
      <div className="ov-split">
        <ActivityChart activity={activity} counts={counts} />
        <Revenue revenue={revenue} />
      </div>
      <DailyActivity key={period.from} activity={activity} />
    </section>
  );
}
