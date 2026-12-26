import { useState } from "react";
import { formatAdminMoney } from "@/services/adminService.js";
import { Empty, Status, Table } from "./AdminUI.jsx";
export function AdminOrders({ data }) {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [selected, setSelected] = useState(null);
  const orders = data.orders.filter(
    (order) =>
      `${order.id} ${data.users.find((user) => user.id === order.userId)?.email}`
        .toLowerCase()
        .includes(query.toLowerCase()) &&
      (!status || order.status === status),
  );
  return (
    <>
      <h1>Đơn hàng & giao dịch</h1>
      <p className="admin-lead">
        Trạng thái thanh toán được xác nhận từ backend, không cập nhật thủ công.
      </p>
      <section className="admin-panel">
        <div className="admin-toolbar">
          <input
            type="search"
            aria-label="Tìm đơn hàng"
            placeholder="Mã đơn hoặc email…"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
          />
          <select
            aria-label="Lọc trạng thái đơn"
            value={status}
            onChange={(event) => setStatus(event.target.value)}
          >
            <option value="">Mọi trạng thái</option>
            <option value="PAID">Đã thanh toán</option>
            <option value="PENDING">Đang chờ</option>
          </select>
        </div>
        {orders.length ? (
          <Table
            headings={["Mã đơn", "Người mua", "Tổng tiền", "Đơn hàng", "Thanh toán", "Chi tiết"]}
          >
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{order.id}</td>
                <td>{data.users.find((user) => user.id === order.userId)?.email}</td>
                <td>{formatAdminMoney(order.total)}</td>
                <td>
                  <Status value={order.status} />
                </td>
                <td>
                  <Status value={order.paymentStatus} />
                </td>
                <td>
                  <button onClick={() => setSelected(order)}>Xem</button>
                </td>
              </tr>
            ))}
          </Table>
        ) : (
          <Empty />
        )}
      </section>
      {selected && (
        <section className="admin-panel" aria-label="Chi tiết đơn hàng">
          <div className="admin-panel-heading">
            <h2>{selected.id}</h2>
            <button onClick={() => setSelected(null)}>Đóng chi tiết</button>
          </div>
          <p>{selected.courseTitle}</p>
          <p>
            Tổng tiền: <strong>{formatAdminMoney(selected.total)}</strong>
          </p>
          <p>
            Thanh toán:{" "}
            {selected.paidAt
              ? new Date(selected.paidAt).toLocaleString("vi-VN")
              : "Chưa có thời điểm thanh toán"}
          </p>
          <p className="admin-muted">Dữ liệu commerce minh họa, không phải giao dịch thật.</p>
        </section>
      )}
    </>
  );
}
