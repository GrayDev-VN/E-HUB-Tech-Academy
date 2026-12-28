import { X } from "lucide-react";
import { formatCoursePrice } from "@/lib/format.js";

export default function AppliedFilters({ filters, categories, onChange }) {
  const active = [];
  if (filters.q) active.push(["q", "“" + filters.q + "”", ""]);
  const category = categories.find((item) => item.id === filters.categoryId);
  if (category && category.id !== "all") active.push(["categoryId", category.label, "all"]);
  if (filters.priceType !== "all")
    active.push(["priceType", filters.priceType === "FREE" ? "Miễn phí" : "Trả phí", "all"]);
  for (const [key, label] of [
    ["minPrice", "Từ"],
    ["maxPrice", "Đến"],
  ]) {
    if (filters[key] !== "") {
      const amount = Number(filters[key]);
      active.push([key, label + " " + (amount === 0 ? "0 ₫" : formatCoursePrice(amount)), ""]);
    }
  }
  if (!active.length) return null;
  return (
    <div className="catalog-applied" role="group" aria-label="Bộ lọc đang áp dụng">
      {active.map(([key, label, reset]) => (
        <button
          type="button"
          key={key}
          aria-label={"Bỏ bộ lọc " + label}
          onClick={() => onChange({ [key]: reset })}
        >
          <span>{label}</span>
          <X size={14} aria-hidden="true" />
        </button>
      ))}
      {active.length > 1 && (
        <button
          type="button"
          onClick={() => onChange(Object.fromEntries(active.map(([key, , reset]) => [key, reset])))}
        >
          Xóa tất cả
        </button>
      )}
    </div>
  );
}
