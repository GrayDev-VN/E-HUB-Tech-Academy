import test from "node:test";
import assert from "node:assert/strict";
import { readCatalogFilters, selectCatalogCourses, catalogUrl } from "./catalogCourses.js";
const courses = Array.from({ length: 8 }, (_, i) => ({
  id: i,
  title: `Course ${i}`,
  description: "Lập trình",
  audience: "Beginner",
  price: i * 100,
  category: i % 2 ? "cloud" : "backend",
}));
test("filters search without accents, category, fee and inclusive price boundaries together", () => {
  const filters = readCatalogFilters(
    "?q=lap+trinh&categoryId=cloud&priceType=PAID&minPrice=100&maxPrice=300",
  );
  assert.deepEqual(
    selectCatalogCourses(courses, filters).courses.map((c) => c.id),
    [1, 3],
  );
  assert.deepEqual(
    selectCatalogCourses(courses, readCatalogFilters("?priceType=FREE")).courses.map((c) => c.id),
    [0],
  );
});
test("sorts before pagination and clamps out-of-range page", () => {
  const result = selectCatalogCourses(courses, readCatalogFilters("?sort=price,desc&page=999"));
  assert.equal(result.page, 1);
  assert.equal(result.totalPages, 2);
  assert.deepEqual(
    result.courses.map((c) => c.id),
    [1, 0],
  );
  assert.equal(selectCatalogCourses(courses, readCatalogFilters("?q=missing")).totalPages, 0);
});
test("normalizes invalid URL values and round trips valid filters", () => {
  const invalid = readCatalogFilters(
    "?categoryId=bad&priceType=bad&minPrice=-5&maxPrice=Infinity&page=-2&sort=bad",
  );
  assert.equal(invalid.categoryId, "all");
  assert.equal(invalid.minPrice, "");
  assert.equal(invalid.maxPrice, "");
  assert.equal(invalid.page, 0);
  const filters = readCatalogFilters(
    "?q=Spring+Boot&categoryId=backend&priceType=PAID&page=1&minPrice=100&sort=price,asc",
  );
  assert.deepEqual(readCatalogFilters(catalogUrl(filters).split("?")[1]), filters);
});
