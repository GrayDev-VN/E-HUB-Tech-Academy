export function Status({ value }) {
  const labels = {
    ACTIVE: "Hoạt động",
    BLOCKED: "Đã khóa",
    FREE: "Miễn phí",
    ADMIN: "Quản trị",
    LEARNER: "Học viên",
    PAID: "Đã thanh toán",
    PENDING: "Đang chờ",
    SUCCESS: "Thành công",
    REQUESTED: "Chờ duyệt",
    APPROVED: "Đã duyệt",
    REJECTED: "Từ chối",
    FAILED: "Thất bại",
  };
  return (
    <span className={`admin-status status-${value.toLowerCase()}`}>{labels[value] || value}</span>
  );
}
export function Empty({ children = "Không có kết quả phù hợp." }) {
  return (
    <div className="admin-empty">
      <span aria-hidden="true">◇</span>
      <h2>Chưa có dữ liệu</h2>
      <p>{children}</p>
    </div>
  );
}
export function Field({ label, children, hint }) {
  return (
    <label className="admin-field">
      <span>{label}</span>
      {children}
      {hint && <small>{hint}</small>}
    </label>
  );
}
export function Table({ headings, children }) {
  return (
    <div
      className="admin-table-wrap"
      tabIndex={0}
      role="region"
      aria-label="Bảng dữ liệu, có thể cuộn ngang"
    >
      <table>
        <thead>
          <tr>
            {headings.map((heading) => (
              <th scope="col" key={heading}>
                {heading}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}
