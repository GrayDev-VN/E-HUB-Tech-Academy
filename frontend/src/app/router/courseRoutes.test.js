import test from "node:test";
import assert from "node:assert/strict";
import { courseDetailUrl, isCourseDetailPath, readCourseId } from "../../lib/routes.js";

test("detail IDs round trip and allow a trailing slash", () => {
  for (const id of ["demo-java", "sample id", "nội-dung"]) {
    assert.equal(readCourseId(courseDetailUrl(id)), id);
    assert.equal(readCourseId(`${courseDetailUrl(id)}/`), id);
  }
});
test("catalog and nested paths are not course details", () => {
  for (const path of [
    "/",
    "/courses",
    "/courses/",
    "/courses/demo-java/video",
    "/reset-password",
  ]) {
    assert.equal(isCourseDetailPath(path), false);
    assert.equal(readCourseId(path), null);
  }
});
test("malformed encoding and encoded path separators fail safely", () => {
  for (const path of ["/courses/%E0%A4", "/courses/%2F", "/courses/demo%5Cjava"]) {
    assert.equal(readCourseId(path), null);
  }
  assert.equal(readCourseId("/courses/unknown-course"), "unknown-course");
});
