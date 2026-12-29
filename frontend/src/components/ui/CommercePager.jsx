import "./CommercePager.css";

export default function CommercePager({ result, label, onChange }) {
  if (!result || result.totalPages <= 1) return null;
  const { page, totalPages } = result;
  return (
    <nav aria-label={label} className="commerce-pager">
      <button type="button" disabled={page === 0} onClick={() => onChange(page - 1)}>
        Trang trước
      </button>
      <span aria-live="polite">
        Trang {page + 1} / {totalPages}
      </span>
      <button type="button" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>
        Trang sau
      </button>
    </nav>
  );
}
