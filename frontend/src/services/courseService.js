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
  if (import.meta.env?.VITE_PREVIEW_COURSE_ID && id === import.meta.env?.VITE_PREVIEW_COURSE_ID)
    return { ...catalogDemoCourses[0], id, title: "Khóa học" };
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
  return readVideos(
    import.meta.env?.VITE_PREVIEW_COURSE_ID && id === import.meta.env?.VITE_PREVIEW_COURSE_ID
      ? catalogDemoCourses[0].id
      : id,
  );
}
export function getCoursePresentation(course) {
  return readPresentation(course);
}
