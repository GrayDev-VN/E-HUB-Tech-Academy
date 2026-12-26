import { useState } from "react";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

export default function AdminCommerce({ section, data, api, refresh, notify }) {
  const [busy, setBusy] = useState(false);
  async function review(event, id) {
    event.preventDefault();
    const reason = new FormData(event.currentTarget).get("reason");
    const decision = event.nativeEvent.submitter?.value;
    if (!decision) return;
    setBusy(true);
    try {
      await api("/admin/refunds/" + id + "/review", { method: "POST", body: { decision, reason } });
      notify("Đã lưu quyết định hoàn tiền.");
    } catch (error) {
      notify(error.message);
    } finally {
      refresh();
      setBusy(false);
    }
  }
  if (section === "refunds") return <section className="admin-panel">
    <h1>Hoàn tiền</h1>
    {!data.length && <p>Chưa có yêu cầu hoàn tiền.</p>}
    {data.map((row) => <article key={row.id}>
      <h2>{money.format(row.amount)} · {row.status}</h2>
      <p>{row.reason}</p>
      {row.status === "REQUESTED" && <form onSubmit={(event) => review(event, row.id)}>
        <label>Ghi chú <input name="reason" maxLength={1000} /></label>
        <button type="submit" disabled={busy} value="APPROVE">Duyệt hoàn tiền</button>
        <button type="submit" disabled={busy} value="REJECT">Từ chối</button>
      </form>}
    </article>)}
  </section>;

  return <section className="admin-panel">
    <h1>Đơn hàng</h1>
    {!data.orders.length && <p>Chưa có đơn hàng.</p>}
    <ul>{data.orders.map((order) => <li key={order.id}>
      {order.items.map((item) => item.courseTitle).join(", ")} · {money.format(order.total)} · {order.status}
    </li>)}</ul>
    <h2>Giao dịch PayOS</h2>
    {!data.transactions.length && <p>Chưa có giao dịch.</p>}
    <ul>{data.transactions.map((row) => <li key={row.paymentId}>
      {row.learnerEmail} · {money.format(row.amount)} · {row.status} · {row.providerReference || row.orderId}
    </li>)}</ul>
  </section>;
}
