import AdminCommerce from "../components/AdminCommerce.jsx";
import AdminDashboard from "../components/AdminDashboard.jsx";
import { AdminUsers } from "../components/AdminUsers.jsx";
import { AdminNotifications } from "../components/AdminNotifications.jsx";
import AdminForumTaxonomy from "../components/AdminForumTaxonomy.jsx";
import { AdminSettings } from "../components/AdminSettings.jsx";
import { useEffect, useState } from "react";
import { listAll, request } from "@/services/liveApi.js";
import AdminLayout from "../components/AdminLayout.jsx";
import {
  AdminCatalog,
  AdminCourseEditor,
  AdminCategories,
  AdminCourseMedia,
} from "../components/AdminLiveCatalog.jsx";
import "../styles/AdminPage.css";
import "../styles/Overview.css";

const liveSections = ["categories", "courses", "media"];

function dashboardPath(days) {
  // The API groups by UTC day and excludes the end of the requested period.
  const to = new Date();
  to.setUTCHours(24, 0, 0, 0);
  const from = new Date(to);
  from.setUTCDate(from.getUTCDate() - days);
  const range = new URLSearchParams({ from: from.toISOString(), to: to.toISOString() });
  return "/admin/dashboard?" + range;
}

export default function AdminPage({ section = "dashboard", id, navigate, session }) {
  const { token, user, logout } = session;
  const [pages, setPages] = useState({orders:0, transactions:0, refunds:0, exceptions:0});
  const [snapshot, setSnapshot] = useState(null);
  const [days, setDays] = useState(30);
  const [revision, setRevision] = useState(0);
  const [message, setMessage] = useState("");
  const [createdCourse, setCreatedCourse] = useState(null);
  const refresh = () => setRevision((value) => value + 1);

  useEffect(() => {
    const controller = new AbortController();
    const options = { token, signal: controller.signal };
    let load;
    if (liveSections.includes(section)) {
      load = Promise.all([
        listAll("/admin/categories", options),
        listAll("/admin/courses", options),
      ]).then(([categories, courses]) => ({ categories, courses }));
    } else if (section === "dashboard") {
      load = request(dashboardPath(days), options);
    } else if (section === "users") {
      load = listAll("/admin/users", options);
    } else if (section === "notifications") {
      load = Promise.all([
        listAll("/me/notifications", options),
        listAll("/admin/support-requests", options),
      ]).then(([notifications, support]) => ({ notifications, support }));
    } else if (section === "taxonomy") {
      load = Promise.all([listAll("/forum/topics", options), listAll("/forum/tags", options)]).then(
        ([topics, tags]) => ({ topics, tags }),
      );
    } else if (section === "orders") {
      load = Promise.all([
        request("/admin/orders?page="+pages.orders, options),
        request("/admin/transactions?page="+pages.transactions, options),
        request("/admin/payment-exceptions?page="+pages.exceptions, options),
      ]).then(([orders, transactions, exceptions]) => ({ orders, transactions, exceptions }));
    } else if (section === "refunds") {
      load = request("/admin/refunds?page="+pages.refunds, options);
    } else if (section === "settings") {
      load = request("/admin/settings", options);
    }
    if (!load) load = Promise.resolve({ unavailable: true });
    load
      .then((data) => {
        if (!controller.signal.aborted)
          setSnapshot({ token, section, days, data, unavailable: data?.unavailable });
      })
      .catch((error) => {
        if (!controller.signal.aborted) setSnapshot({ token, section, error: error.message });
      });
    return () => controller.abort();
  }, [token, revision, section, days, pages]);

  const current = snapshot?.token === token && snapshot?.section === section ? snapshot : null;
  const api = (path, options) => request(path, { ...options, token });
  const props = {
    api,
    data: current?.data,
    refresh,
    notify: setMessage,
    navigate,
    token,
    setCreatedCourse,
  };
  let content;
  if (current?.error) {
    content = (
      <>
        <h1>Không tải được dữ liệu</h1>
        <p role="alert">{current.error}</p>
        <button onClick={refresh}>Thử lại</button>
      </>
    );
  } else if (!current || (!current.data && !current.unavailable)) {
    content = <p role="status">Đang tải dữ liệu quản trị…</p>;
  } else if (section === "dashboard") {
    content = (
      <AdminDashboard
        data={current.data}
        days={days}
        onDaysChange={setDays}
        pending={current.days !== days}
      />
    );
  } else if (section === "users") {
    content = (
      <AdminUsers data={current.data} refresh={refresh} notify={setMessage} token={token} id={id} />
    );
  } else if (section === "notifications") {
    content = (
      <AdminNotifications data={current.data} refresh={refresh} notify={setMessage} token={token} />
    );
  } else if (section === "taxonomy") {
    content = <AdminForumTaxonomy {...props} />;
  } else if (section === "settings") {
    content = <AdminSettings {...props} />;
  } else if (section === "orders" || section === "refunds") {
    content = <AdminCommerce setPage={(key,value)=>setPages(current=>({...current,[key]:value}))} key={section} section={section} {...props} />;
  } else if (current.unavailable) {
    content = (
      <section className="admin-panel">
        <h1>
          {section === "orders" ? "Đơn hàng" : section === "refunds" ? "Hoàn tiền" : "Cấu hình"}
        </h1>
        <p>
          Dữ liệu thật cho mục này chưa có API trong phạm vi hiện tại. Mục payment và các màn hình
          phụ thuộc payment đang chờ hoàn thành task payment.
        </p>
      </section>
    );
  } else if (section === "categories") {
    content = <AdminCategories {...props} />;
  } else if (section === "courses") {
    const course =
      current.data.courses.find((row) => row.id === id) ??
      (createdCourse?.id === id ? createdCourse : undefined);
    content = id ? (
      id === "new" || course ? (
        <AdminCourseEditor key={id} {...props} course={course} />
      ) : (
        <>
          <h1>Không tìm thấy khóa học</h1>
          <a href="/admin/courses">Về danh sách</a>
        </>
      )
    ) : (
      <AdminCatalog {...props} />
    );
  } else if (section === "media") {
    content = <AdminCourseMedia {...props} />;
  }

  return (
    <AdminLayout section={section} user={user} logout={logout} session={session}>
      {message && (
        <div role="status" className="admin-feedback">
          {message}
          <button onClick={() => setMessage("")}>Đóng</button>
        </div>
      )}
      {content}
    </AdminLayout>
  );
}
