import { useState } from "react";
import { Empty, Field, Table } from "./AdminUI.jsx";

export default function AdminForumTaxonomy({ data, api, refresh, notify }) {
  const [kind, setKind] = useState("topics");
  const [editing, setEditing] = useState(null);
  const [name, setName] = useState("");
  const [slug, setSlug] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const rows = data[kind] || [];
  const label = kind === "topics" ? "chuyên mục" : "thẻ";

  function reset() {
    setEditing(null); setName(""); setSlug(""); setError("");
  }

  async function save(event) {
    event.preventDefault();
    setBusy(true); setError("");
    try {
      await api(`/admin/forum/${kind}${editing ? `/${editing.id}` : ""}`, {
        method: editing ? "PATCH" : "POST", body: { name: name.trim(), slug: slug.trim().toLowerCase() },
      });
      reset(); refresh(); notify(`Đã lưu ${label}.`);
    } catch (failure) { setError(failure.message); }
    finally { setBusy(false); }
  }

  async function remove(item) {
    if (!window.confirm(`Xóa ${label} “${item.name}”?`)) return;
    setBusy(true); setError("");
    try {
      await api(`/admin/forum/${kind}/${item.id}`, { method: "DELETE" });
      if (editing?.id === item.id) reset();
      refresh(); notify(`Đã xóa ${label}.`);
    } catch (failure) { setError(failure.message); }
    finally { setBusy(false); }
  }

  return (
    <>
      <h1>Chủ đề và thẻ diễn đàn</h1>
      <p className="admin-lead">Quản lý taxonomy đang được dùng trong bài viết diễn đàn.</p>
      <div className="admin-actions" role="group" aria-label="Loại nội dung">
        <button type="button" aria-pressed={kind === "topics"} onClick={() => { setKind("topics"); reset(); }}>Chuyên mục</button>
        <button type="button" aria-pressed={kind === "tags"} onClick={() => { setKind("tags"); reset(); }}>Thẻ</button>
      </div>
      {error && <p role="alert" className="admin-error">{error}</p>}
      <div className="admin-editor-grid">
        <section className="admin-panel">
          {rows.length ? <Table headings={["Tên", "Slug", "Thao tác"]}>
            {rows.map((item) => <tr key={item.id}><td>{item.name}</td><td>{item.slug}</td><td><div className="admin-actions">
              <button type="button" disabled={busy} onClick={() => { setEditing(item); setName(item.name); setSlug(item.slug); setError(""); }}>Sửa</button>
              <button type="button" className="danger" disabled={busy} onClick={() => remove(item)}>Xóa</button>
            </div></td></tr>)}
          </Table> : <Empty>Chưa có {label} nào.</Empty>}
        </section>
        <section className="admin-panel">
          <h2>{editing ? "Sửa" : "Tạo"} {label}</h2>
          <form onSubmit={save}>
            <Field label="Tên"><input required maxLength={255} value={name} onChange={(event) => setName(event.target.value)} /></Field>
            <Field label="Slug"><input required maxLength={255} pattern="[a-z0-9]+(-[a-z0-9]+)*" value={slug} onChange={(event) => setSlug(event.target.value)} /></Field>
            <div className="admin-actions"><button className="primary" type="submit" disabled={busy}>{busy ? "Đang lưu…" : editing ? "Lưu thay đổi" : `Tạo ${label}`}</button>{editing && <button type="button" disabled={busy} onClick={reset}>Hủy</button>}</div>
          </form>
        </section>
      </div>
    </>
  );
}
