import assert from "node:assert/strict";
import test from "node:test";
import { filterCourses } from "./courseFilters.js";
import { normalizeSearch } from "../../../lib/search.js";
import { formatCoursePrice } from "../../../lib/format.js";

const courses = [
  {
    id: "a",
    title: "Kiến trúc sự kiện",
    description: "Kafka và xử lý sự kiện",
    audience: "Backend",
    category: "backend",
    price: 1000,
  },
  {
    id: "b",
    title: "Docker cơ bản",
    description: "Container",
    audience: "DevOps",
    category: "cloud",
    price: 0,
  },
  {
    id: "c",
    title: "Cloud nâng cao",
    description: "AWS",
    audience: "Architect",
    category: "cloud",
    price: 2000,
  },
];

test("search supports Vietnamese accents, case and surrounding whitespace", () => {
  assert.equal(normalizeSearch("  ĐIỆN TOÁN  "), "dien toan");
  assert.deepEqual(
    filterCourses(courses, { query: " SU KIEN " }).map((c) => c.id),
    ["a"],
  );
});

test("combines category and fee filters without changing input data", () => {
  assert.deepEqual(
    filterCourses(courses, { category: "cloud", priceType: "free" }).map((c) => c.id),
    ["b"],
  );
  assert.deepEqual(
    filterCourses(courses, { category: "cloud", priceType: "paid" }).map((c) => c.id),
    ["c"],
  );
  assert.equal(courses.length, 3);
});

test("empty query restores results and unknown query produces an empty state", () => {
  assert.deepEqual(filterCourses(courses), courses);
  assert.deepEqual(filterCourses(courses, { query: "does not exist" }), []);
  assert.deepEqual(filterCourses(courses, { query: "AWS", category: "backend" }), []);
});

test("formats free courses separately from paid course prices", () => {
  assert.equal(formatCoursePrice(0), "Miễn phí");
  assert.match(formatCoursePrice(2890000), /2\.890\.000/);
});
