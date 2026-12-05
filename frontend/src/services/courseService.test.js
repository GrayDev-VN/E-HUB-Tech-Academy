import test from "node:test";
import assert from "node:assert/strict";
import {
  getCourses,
  getCourseById,
  getFeaturedCourses,
  getRelatedCourses,
  getCourseVideos,
} from "./courseService.js";
test("course preview service isolates list ordering and returns the selected course", () => {
  const list = getCourses();
  const id = list[0].id;
  list.reverse();
  list.pop();
  assert.equal(getCourses()[0].id, id);
  assert.equal(getCourseById(id).id, id);
  assert.equal(getCourseById("missing"), undefined);
  assert.ok(getFeaturedCourses().every((course) => getCourseById(course.id)));
});
test("related courses exclude the current course and videos remain flat", () => {
  const course = getCourseById("demo-java");
  assert.ok(
    getRelatedCourses(course.id, 2).every(
      (item) => item.id !== course.id && item.category === course.category,
    ),
  );
  assert.ok(getRelatedCourses(course.id, 2).length <= 2);
  assert.deepEqual(getRelatedCourses("missing"), []);
  assert.ok(
    getCourseVideos(course.id).every((video) => typeof video.title === "string" && !video.chapters),
  );
});
