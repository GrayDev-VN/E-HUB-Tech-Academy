import { useState } from "react";
import { formatAdminMoney } from "@/services/adminService.js";
import { Empty, Field, Status } from "./AdminUI.jsx";
export function AdminRefunds({ data, setData, notify, confirmAction }) {
  const [reasons, setReasons] = useState({});
  function review(item, status) {
    const reason = (reasons[item.id] || "").trim();
    if (!reason) {
      notify("Nhập lý do xử lý trước khi duyệt hoặc từ chối.");
      return;
    }
    confirmAction(`${status === "APPROVED" ? "Duyệt" : "Từ chối"} yêu cầu mẫu ${item.id}?`, () => {
      setData((previous) => ({
        ...previous,
        refunds: previous.refunds.map((row) =>
          row.id === item.id ? { ...row, status, reviewReason: reason } : row,
        ),
      }));
      notify("Đã cập nhật yêu cầu mẫu; chưa gửi provider và chưa thay đổi quyền học.");
    });
  }
  return (
    <>
      <h1>Yêu cầu hoàn tiền</h1>
      <p className="admin-lead">Duyệt yêu cầu và hoàn tiền thành công là hai bước riêng biệt.</p>
      {data.refunds.length ? (
        data.refunds.map((item) => (
          <section className="admin-panel" key={item.id}>
            <div className="admin-panel-heading">
              <h2>{item.id}</h2>
              <Status value={item.status} />
            </div>
            <dl>
              <dt>Đơn hàng</dt>
              <dd>{item.orderId}</dd>
              <dt>Người yêu cầu</dt>
              <dd>{data.users.find((user) => user.id === item.userId)?.email}</dd>
              <dt>Số tiền yêu cầu</dt>
              <dd>{formatAdminMoney(item.amount)}</dd>
              <dt>Lý do</dt>
              <dd>{item.reason}</dd>
            </dl>
            {item.status === "REQUESTED" ? (
              <>
                <Field label="Lý do xử lý">
                  <textarea
                    rows={3}
                    maxLength={2000}
                    value={reasons[item.id] || ""}
                    onChange={(event) => setReasons({ ...reasons, [item.id]: event.target.value })}
                  />
                </Field>
                <div className="admin-actions">
                  <button className="primary" onClick={() => review(item, "APPROVED")}>
                    Duyệt yêu cầu mẫu
                  </button>
                  <button className="danger" onClick={() => review(item, "REJECTED")}>
                    Từ chối
                  </button>
                </div>
              </>
            ) : (
              <p>Lý do xử lý: {item.reviewReason}</p>
            )}
          </section>
        ))
      ) : (
        <Empty />
      )}
    </>
  );
}
