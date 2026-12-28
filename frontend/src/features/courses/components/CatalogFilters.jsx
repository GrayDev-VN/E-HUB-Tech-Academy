import { useState } from "react";
import { ChevronDown, SlidersHorizontal } from "lucide-react";

export default function CatalogFilters({ filters, categories, onChange, onReset }) {
  const [expanded, setExpanded] = useState(false);
  const [error, setError] = useState("");
  const [priceType, setPriceType] = useState(filters.priceType);

  function submit(event) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const minPrice = data.get("minPrice").trim();
    const maxPrice = data.get("maxPrice").trim();
    if (minPrice && maxPrice && Number(minPrice) > Number(maxPrice)) {
      setError("Giá tối đa cần lớn hơn hoặc bằng giá tối thiểu.");
      event.currentTarget.elements.maxPrice.focus();
      return;
    }
    setExpanded(false);
    onChange({
      q: data.get("q").trim(),
      categoryId: data.get("categoryId"),
      priceType,
      minPrice,
      maxPrice,
    });
  }

  return (
    <aside className="catalog-filters" aria-label="Bộ lọc khóa học">
      <button
        type="button"
        className="catalog-filter-toggle"
        aria-expanded={expanded}
        aria-controls="catalog-filter-form"
        onClick={() => setExpanded(!expanded)}
      >
        <SlidersHorizontal aria-hidden="true" size={17} /> Bộ lọc khóa học{" "}
        <ChevronDown aria-hidden="true" size={17} />
      </button>
      <form id="catalog-filter-form" onSubmit={submit} onChange={() => setError("")}>
        <label className="catalog-design-search">
          Tìm khóa học
          <input type="search" name="q" defaultValue={filters.q} placeholder="Ví dụ: Spring Boot" />
        </label>
        <fieldset className="catalog-category-options">
          <legend>Danh mục</legend>
          {categories.map(({ id, label }) => (
            <label className="catalog-radio" key={id}>
              <input
                type="radio"
                name="categoryId"
                value={id}
                defaultChecked={filters.categoryId === id}
              />
              {label}
            </label>
          ))}
        </fieldset>
        <fieldset>
          <legend>Loại khóa</legend>
          <div className="catalog-design-types">
            {[
              ["all", "Tất cả"],
              ["FREE", "Miễn phí"],
              ["PAID", "Trả phí"],
            ].map(([type, label]) => (
              <button
                key={type}
                type="button"
                aria-pressed={type === priceType}
                onClick={() => setPriceType(type)}
              >
                {label}
              </button>
            ))}
          </div>
        </fieldset>
        <fieldset>
          <legend>Khoảng giá (VND)</legend>
          <div className="catalog-design-prices">
            <input
              aria-label="Giá từ"
              name="minPrice"
              type="number"
              min="0"
              max="9007199254740991"
              placeholder="Từ"
              defaultValue={filters.minPrice}
            />
            <input
              aria-label="Giá đến"
              name="maxPrice"
              type="number"
              min="0"
              max="9007199254740991"
              placeholder="Đến"
              defaultValue={filters.maxPrice}
              aria-invalid={!!error}
              aria-describedby={error ? "catalog-price-error" : undefined}
            />
          </div>
          {error && (
            <p className="catalog-error" id="catalog-price-error" role="alert">
              {error}
            </p>
          )}
        </fieldset>
        <div className="catalog-design-actions">
          <button className="home-button course-design-primary" type="submit">
            Áp dụng
          </button>
          <button
            className="home-button course-design-secondary"
            type="button"
            onClick={(event) => {
              event.currentTarget.form.reset();
              setError("");
              setPriceType("all");
              onReset();
            }}
          >
            Xóa lọc
          </button>
        </div>
      </form>
    </aside>
  );
}
