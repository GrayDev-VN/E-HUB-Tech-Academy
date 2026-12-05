import { useState } from "react";
import { SlidersHorizontal } from "lucide-react";

export default function CatalogFilters({ filters, onChange, onReset }) {
  const [error, setError] = useState("");
  function submitPrice(event) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const minPrice = data.get("minPrice").trim();
    const maxPrice = data.get("maxPrice").trim();
    if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
      setError("Giá tối đa cần lớn hơn hoặc bằng giá tối thiểu.");
      event.currentTarget.elements.maxPrice.focus();
      return;
    }
    setError("");
    onChange({ minPrice, maxPrice });
  }
  return (
    <aside className="catalog-filters" aria-labelledby="catalog-filter-title">
      <div className="catalog-filter-heading">
        <h2 id="catalog-filter-title">
          <SlidersHorizontal size={18} />
          Bộ lọc khóa học
        </h2>
        <button type="button" className="home-text-button" onClick={onReset}>
          Đặt lại
        </button>
      </div>
      <fieldset>
        <legend>Học phí</legend>
        {[
          ["all", "Tất cả học phí"],
          ["FREE", "Miễn phí"],
          ["PAID", "Có phí"],
        ].map(([value, label]) => (
          <label className="catalog-radio" key={value}>
            <input
              type="radio"
              name="priceType"
              value={value}
              checked={filters.priceType === value}
              onChange={() => onChange({ priceType: value })}
            />
            {label}
          </label>
        ))}
      </fieldset>
      <form onSubmit={submitPrice} onChange={() => setError("")}>
        <fieldset>
          <legend>Khoảng học phí (VNĐ)</legend>
          <label className="catalog-price-field">
            Từ
            <input
              name="minPrice"
              type="number"
              min="0"
              max="9007199254740991"
              step="1"
              placeholder="0"
              defaultValue={filters.minPrice}
            />
          </label>
          <label className="catalog-price-field">
            Đến
            <input
              name="maxPrice"
              type="number"
              min="0"
              max="9007199254740991"
              step="1"
              placeholder="Không giới hạn"
              defaultValue={filters.maxPrice}
              aria-invalid={!!error}
              aria-describedby={error ? "catalog-price-error" : undefined}
            />
          </label>
          {error && (
            <p className="catalog-error" id="catalog-price-error" role="alert">
              {error}
            </p>
          )}
          <button className="home-button home-button-secondary catalog-apply" type="submit">
            Áp dụng khoảng giá
          </button>
        </fieldset>
      </form>
      <div className="catalog-filter-note">
        <strong>Chọn điều phù hợp với bạn.</strong>
        <p>Bắt đầu từ khóa nền tảng, hoặc tìm chủ đề tiếp theo cho hành trình học của mình.</p>
      </div>
    </aside>
  );
}
