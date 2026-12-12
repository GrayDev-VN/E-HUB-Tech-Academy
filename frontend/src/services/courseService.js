import { catalogDemoCourses } from "../mocks/courses.js";
import { homeDemoCourses } from "../mocks/featuredCourses.js";
import { getCourseVideos as readVideos } from "../mocks/videos.js";
import { getCoursePresentation as readPresentation } from "../mocks/courseDetails.js";

// Synchronous preview adapter. No HTTP request or backend mutation is made here.
// Pages consume this boundary instead of importing fixtures directly.
export function getCourses() {
  return [...catalogDemoCourses];
}
export function getFeaturedCourses() {
  return [...homeDemoCourses];
}
export function getCourseById(id) {
  return catalogDemoCourses.find((course) => course.id === id);
}
export function getRelatedCourses(id, limit = 3) {
  const selected = getCourseById(id);
  return selected
    ? catalogDemoCourses
        .filter((course) => course.id !== id && course.category === selected.category)
        .slice(0, limit)
    : [];
}
export function getCourseVideos(id) {
  return readVideos(id);
}
export function getCoursePresentation(course) {
  return readPresentation(course);
}
