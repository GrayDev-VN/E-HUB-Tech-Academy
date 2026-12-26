import { useState } from "react";
import { adminId } from "@/services/adminService.js";
import { Empty, Field, Table } from "./AdminUI.jsx";
export function AdminTaxonomy({ data, setData, notify, confirmAction, collection = "categories" }) {
  const [editing, setEditing] = useState(null);
  const [name, setName] = useState("");
  const [slug, setSlug] = useState("");
  const [error, setError] = useState("");
  const title = { categories: "Danh mục", topics: "Chủ đề", tags: "Thẻ" }[collection];
  function reset() {
    setEditing(null);
    setName("");
    setSlug("");
    setError("");
  }
  function save(event) {
    event.preventDefault();
    const normalized = slug.trim().toLowerCase();
    if (!name.trim()) {
      setError("Tên không được để trống.");
      return;
    }
    if (data[collection].some((item) => item.slug === normalized && item.id !== editing)) {
      setError("Slug đã tồn tại (409).");
      return;
    }
    const row = { id: editing || adminId(), name: name.trim(), slug: normalized };
    setData((previous) => ({
      ...previous,
      [collection]: editing
        ? previous[collection].map((item) => (item.id === editing ? row : item))
        : [...previous[collection], row],
    }));
    reset();
    notify("Đã lưu trong bản mẫu.");
  }
  return (
    <>
      <h1>{title}</h1>
      <p className="admin-lead">Sắp xếp nội dung để người học dễ tìm thấy điều cần học.</p>
      <div className="admin-editor-grid">
        <section className="admin-panel">
          {data[collection].length ? (
            <Table headings={["Tên", "Slug", "Thao tác"]}>
              {data[collection].map((item) => (
                <tr key={item.id}>
                  <td>
                    <strong>{item.name}</strong>
                  </td>
                  <td>{item.slug}</td>
                  <td>
                    <div className="admin-actions">
                      <button
                        onClick={() => {
                          setEditing(item.id);
                          setName(item.name);
                          setSlug(item.slug);
                          setError("");
                        }}
                      >
                        Sửa
                      </button>
                      <button
                        className="danger"
                        onClick={() => {
                          if (
                            collection === "categories" &&
                            data.courses.some((course) => course.categoryId === item.id)
                          ) {
                            notify("Danh mục đang có khóa học, không thể xóa (409).");
                            return;
                          }
                          confirmAction(
                            `Xóa ${title.toLowerCase()} “${item.name}” trong bản mẫu?`,
                            () => {
                              setData((previous) => ({
                                ...previous,
                                [collection]: previous[collection].filter(
                                  (row) => row.id !== item.id,
                                ),
                              }));
                              if (editing === item.id) reset();
                              notify("Đã xóa dữ liệu mẫu.");
                            },
                          );
                        }}
                      >
                        Xóa
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </Table>
          ) : (
            <Empty />
          )}
        </section>
        <section className="admin-panel">
          <h2>
            {editing ? "Chỉnh sửa" : "Thêm mới"} {title.toLowerCase()}
          </h2>
          <form onSubmit={save}>
            <Field label="Tên">
              <input
                required
                maxLength={255}
                value={name}
                onChange={(event) => setName(event.target.value)}
              />
            </Field>
            <Field label="Slug">
              <input
                required
                maxLength={255}
                pattern="[a-z0-9]+(-[a-z0-9]+)*"
                value={slug}
                onChange={(event) => setSlug(event.target.value)}
              />
            </Field>
            {error && (
              <p role="alert" className="admin-error">
                {error}
              </p>
            )}
            <div className="admin-actions">
              <button className="primary" type="submit">
                Lưu bản mẫu
              </button>
              {editing && (
                <button type="button" onClick={reset}>
                  Hủy chỉnh sửa
                </button>
              )}
            </div>
          </form>
        </section>
      </div>
    </>
  );
}
