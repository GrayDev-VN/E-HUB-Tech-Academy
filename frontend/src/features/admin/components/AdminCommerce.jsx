import CommercePager from "@/components/ui/CommercePager.jsx";
import { useState } from "react";

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

const reasons = {
  UNKNOWN_LINK: "Không khớp đơn hoặc liên kết",
  AMOUNT_MISMATCH: "Sai số tiền hoặc loại tiền",
  EXTRA_TRANSFER: "Phát sinh thêm giao dịch",
  ALREADY_OWNED: "Đã sở hữu khóa học",
  LATE_TRANSFER: "Tiền đến sau khi đóng liên kết",
  REUSED_REFERENCE: "Trùng mã giao dịch",
  MISSING_CALLBACK: "Đã thu tiền, chờ webhook",
};
export default function AdminCommerce({ setPage, section, data, api, refresh, notify }) {
  const [busy, setBusy] = useState(false);
  async function check(path) {
    setBusy(true);
    try {
      const result = await api(path, { method: "POST" });
      notify(
        result.status === "PROCESSING"
          ? "Lệnh chi đang được xử lý. Không gửi lại lệnh."
          : "Đã kiểm tra trạng thái với payOS.",
      );
    } catch (error) {
      notify(error.message);
    } finally {
      refresh();
      setBusy(false);
    }
  }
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
  if (section === "refunds")
    return (
      <section className="admin-panel">
        <h1>Hoàn tiền</h1>
        {!data.items.length && <p>Chưa có yêu cầu hoàn tiền.</p>}
        {data.items.map((row) => (
          <article key={row.id}>
            <h2>
              {money.format(row.amount)} · {row.status}
            </h2>
            <p>{row.reason}</p>
            {row.status === "PROCESSING" && (
              <button
                type="button"
                disabled={busy}
                onClick={() => check("/admin/refunds/" + row.id + "/check")}
              >
                Kiểm tra lệnh chi
              </button>
            )}
            {row.status === "REQUESTED" && (
              <form onSubmit={(event) => review(event, row.id)}>
                <label>
                  Ghi chú <input name="reason" maxLength={1000} />
                </label>
                <button type="submit" disabled={busy} value="APPROVE">
                  Duyệt hoàn tiền
                </button>
                <button type="submit" disabled={busy} value="REJECT">
                  Từ chối
                </button>
              </form>
            )}
          </article>
        ))}
        <CommercePager
          result={data}
          onChange={(v) => setPage("refunds", v)}
          label="Yêu cầu hoàn tiền"
        />
      </section>
    );

  return (
    <section className="admin-panel">
      <h1>Đơn hàng</h1>
      {!!data.exceptions.items.length && (
        <>
          <h2>Nhật ký đối soát</h2>
          <ul>
            {data.exceptions.items.map((row) => (
              <li key={row.id}>
                Đơn {row.orderCode} · {row.amount.toLocaleString("vi-VN")} {row.currency} ·{" "}
                {reasons[row.reason] || row.reason} · {row.reference}
              </li>
            ))}
          </ul>
          <CommercePager
            result={data.exceptions}
            onChange={(v) => setPage("exceptions", v)}
            label="Nhật ký đối soát"
          />
        </>
      )}
      {!data.orders.items.length && <p>Chưa có đơn hàng.</p>}
      <ul>
        {data.orders.items.map((order) => (
          <li key={order.id}>
            {order.items.map((item) => item.courseTitle).join(", ")} · {money.format(order.total)} ·{" "}
            {order.status}
            {order.status === "PENDING" && order.paymentStatus && (
              <button
                type="button"
                disabled={busy}
                onClick={() => check("/orders/" + order.id + "/check-payment")}
              >
                Đối soát
              </button>
            )}
          </li>
        ))}
      </ul>
      <CommercePager result={data.orders} onChange={(v) => setPage("orders", v)} label="Đơn hàng" />
      <h2>Giao dịch PayOS</h2>
      {!data.transactions.items.length && <p>Chưa có giao dịch.</p>}
      <ul>
        {data.transactions.items.map((row) => (
          <li key={row.paymentId}>
            {row.learnerEmail} · {money.format(row.amount)} · {row.status} ·{" "}
            {row.providerReference || row.orderId}
          </li>
        ))}
      </ul>
      <CommercePager
        result={data.transactions}
        onChange={(v) => setPage("transactions", v)}
        label="Giao dịch"
      />
    </section>
  );
}
