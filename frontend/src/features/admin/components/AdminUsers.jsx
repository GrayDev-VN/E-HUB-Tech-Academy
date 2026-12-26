import { useState } from "react";
import { request } from "@/services/liveApi.js";
import { Empty, Status, Table } from "./AdminUI.jsx";

export function AdminUsers({ data, refresh, notify, token, id }) {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [busy, setBusy] = useState("");
  const users = data.filter((user) =>
    `${user.displayName} ${user.email}`.toLocaleLowerCase("vi").includes(query.toLocaleLowerCase("vi")) && (!status || user.status === status));
  async function toggle(user) {
    const next = user.status === "ACTIVE" ? "BLOCKED" : "ACTIVE";
    if (!window.confirm(`${next === "BLOCKED" ? "Khóa" : "Mở khóa"} tài khoản ${user.email}?`)) return;
    setBusy(user.id);
    try {
      await request(`/admin/users/${user.id}/status`, { method: "PATCH", token, body: { status: next } });
      notify("Đã cập nhật trạng thái tài khoản.");
      refresh();
    } catch (error) { notify(error.message); }
    finally { setBusy(""); }
  }
  if (id) {
    const user = data.find((row) => row.id === id);
    return <><a className="admin-back" href="/admin/users">← Người dùng</a><h1>Thông tin người dùng</h1>{user ? <section className="admin-panel"><h2>{user.displayName}</h2><p>{user.email}</p><Status value={user.role} /><Status value={user.status} /></section> : <Empty />}</>;
  }
  return <><h1>Người dùng</h1><p className="admin-lead">Tài khoản được tải trực tiếp từ PostgreSQL.</p><section className="admin-panel"><div className="admin-toolbar"><input aria-label="Tìm người dùng" type="search" placeholder="Tên hoặc email" value={query} onChange={(event) => setQuery(event.target.value)} /><select aria-label="Trạng thái tài khoản" value={status} onChange={(event) => setStatus(event.target.value)}><option value="">Mọi trạng thái</option><option value="ACTIVE">Hoạt động</option><option value="BLOCKED">Đã khóa</option></select></div>{users.length ? <Table headings={["Người dùng", "Vai trò", "Trạng thái", "Thao tác"]}>{users.map((user) => <tr key={user.id}><td><a className="admin-title-link" href={`/admin/users/${user.id}`}>{user.displayName}</a><small>{user.email}</small></td><td><Status value={user.role} /></td><td><Status value={user.status} /></td><td><button disabled={busy === user.id} onClick={() => toggle(user)}>{busy === user.id ? "Đang lưu…" : user.status === "ACTIVE" ? "Khóa" : "Mở khóa"}</button></td></tr>)}</Table> : <Empty />}</section></>;
}
