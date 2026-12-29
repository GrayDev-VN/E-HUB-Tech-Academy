import { useState } from "react";

const series = [
  ["users", "Tài khoản mới", "#245de0"],
  ["enrollments", "Lượt đăng ký khóa học", "#00867c"],
];

function shortDate(date) {
  const [, month, day] = date.split("-");
  return day + "/" + month;
}

function accumulated(days) {
  let users = 0;
  let enrollments = 0;
  return days.map((day) => {
    users += day.users;
    enrollments += day.enrollments;
    return { date: day.date, users, enrollments };
  });
}

function Plot({ points, cumulative }) {
  const [index, setIndex] = useState(null);
  const point = points[index];
  const peak = Math.max(0, ...points.map((day) => Math.max(day.users, day.enrollments)));
  if (!peak)
    return (
      <p className="ov-empty">Chưa có tài khoản mới hoặc lượt đăng ký khóa học nào trong kỳ.</p>
    );
  const step = Math.ceil(peak / 4);
  const top = step * 4;
  const x = (i) => ((i + 0.5) * 100) / points.length;
  const y = (value) => 100 - (value * 100) / top;
  const labels = Math.min(points.length, 5);

  return (
    <div className="ov-plot" onMouseLeave={() => setIndex(null)}>
      {Array.from({ length: 5 }, (_, i) => (
        <div key={i} className="ov-gridline" style={{ bottom: i * 25 + "%" }}>
          <span>{(i * step).toLocaleString("vi-VN")}</span>
        </div>
      ))}
      {Array.from({ length: labels }, (_, i) => {
        const tick = Math.round((i * (points.length - 1)) / Math.max(1, labels - 1));
        return (
          <span className="ov-tick" key={tick} style={{ left: x(tick) + "%" }}>
            {shortDate(points[tick].date)}
          </span>
        );
      })}
      {!cumulative ? (
        <div className="ov-bars" aria-hidden="true">
          {points.map((day) => (
            <div key={day.date}>
              {series.map(([key, , color]) => (
                <div key={key} style={{ height: 100 - y(day[key]) + "%", background: color }}>
                  {day[key] > 0 && points.length <= 5 && (
                    <strong style={{ color }}>{day[key]}</strong>
                  )}
                </div>
              ))}
            </div>
          ))}
        </div>
      ) : (
        <svg viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
          {series.map(([key, , color]) => {
            const path =
              "M0 " +
              y(points[0][key]) +
              points
                .slice(1)
                .map((p, i) => ` H${x(i + 1)} V${y(p[key])}`)
                .join("") +
              " H100";
            return (
              <g key={key}>
                <defs>
                  <linearGradient id={"ov-" + key} x2="0" y2="1">
                    <stop stopColor={color} stopOpacity=".16" />
                    <stop offset="1" stopColor={color} stopOpacity=".02" />
                  </linearGradient>
                </defs>
                <path d={path + " V100 H0 Z"} fill={`url(#ov-${key})`} />
                <path
                  d={path}
                  fill="none"
                  stroke={color}
                  strokeWidth="2.6"
                  strokeLinejoin="round"
                  vectorEffect="non-scaling-stroke"
                />
              </g>
            );
          })}
        </svg>
      )}
      {cumulative &&
        series.map(([key, , color]) =>
          points.map(
            (p, i) =>
              p[key] !== (points[i - 1]?.[key] ?? 0) && (
                <i
                  key={key + p.date}
                  style={{ left: x(i) + "%", top: y(p[key]) + "%", background: color }}
                />
              ),
          ),
        )}
      {point && (
        <>
          <div className="ov-cursor" style={{ left: x(index) + "%" }} />
          <div
            aria-hidden="true"
            className="ov-tip"
            style={{
              left: x(index) + "%",
              transform: x(index) > 50 ? "translateX(calc(-100% - 8px))" : "translateX(8px)",
            }}
          >
            <b>
              {cumulative ? "Tính đến " : "Ngày "}
              {shortDate(point.date)}
            </b>
            {series.map(([key, label]) => (
              <span key={key}>
                {label} <strong>{point[key]}</strong>
              </span>
            ))}
          </div>
        </>
      )}
      <input
        type="range"
        min={0}
        max={points.length - 1}
        value={index ?? points.length - 1}
        aria-label={cumulative ? "Số cộng dồn đến ngày đã chọn" : "Số đăng ký trong ngày đã chọn"}
        aria-valuetext={
          point &&
          `${shortDate(point.date)}, ${point.users} tài khoản mới, ${point.enrollments} lượt đăng ký khóa học`
        }
        onFocus={(e) => setIndex(Number(e.target.value))}
        onBlur={() => setIndex(null)}
        onChange={(e) => setIndex(Number(e.target.value))}
        onPointerMove={(e) => {
          if (e.pointerType !== "mouse") return;
          const bounds = e.currentTarget.getBoundingClientRect();
          setIndex(
            Math.min(
              points.length - 1,
              Math.max(0, Math.floor(((e.clientX - bounds.left) * points.length) / bounds.width)),
            ),
          );
        }}
      />
    </div>
  );
}

export default function ActivityChart({ activity, counts }) {
  const [cumulative, setCumulative] = useState(false);
  const days = cumulative
    ? accumulated(activity)
    : activity.filter((day) => day.users || day.enrollments);
  return (
    <section className="ov-card ov-trend">
      <div className="ov-row">
        <h2>Hoạt động đăng ký</h2>
        <div className="ov-mode" role="group" aria-label="Cách hiển thị biểu đồ">
          <button aria-pressed={!cumulative} onClick={() => setCumulative(false)}>
            Theo ngày
          </button>
          <button aria-pressed={cumulative} onClick={() => setCumulative(true)}>
            Cộng dồn
          </button>
        </div>
      </div>
      <p className="ov-explanation">
        {cumulative
          ? "Mỗi điểm cho biết tổng số từ đầu kỳ đến hết ngày đó."
          : "Chỉ hiển thị những ngày có tài khoản mới hoặc có người đăng ký khóa học."}
      </p>
      <div className="ov-legend">
        {series.map(([key, label, color]) => (
          <span key={key}>
            <i style={{ background: color }} />
            {label}
          </span>
        ))}
      </div>
      <Plot key={activity[0]?.date + String(cumulative)} points={days} cumulative={cumulative} />
      {counts.enrollments > 0 && (
        <p className="ov-active">
          <strong>
            {counts.activeEnrollments} / {counts.enrollments}
          </strong>{" "}
          lượt đăng ký khóa học còn hiệu lực.
        </p>
      )}
    </section>
  );
}
