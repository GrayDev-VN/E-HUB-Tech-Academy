import test from "node:test";
import assert from "node:assert/strict";
import { resolveAppRoute, isInternalAppPath, getPageTitle } from "./routes.js";
test("route resolver preserves existing URLs and treats nested confirmation separately", () => {
  const cases = [
    ["/", "home"],
    ["/courses/", "courses"],
    ["/courses/demo-java", "course-detail"],
    ["/checkout/demo-ai", "checkout"],
    ["/checkout/demo-ai/confirmation", "payment-confirmation"],
    ["/learn/demo-java", "learn"],
    ["/forum", "forum"],
    ["/forum/new", "forum-compose"],
    ["/forum/posts/demo-kafka", "forum-detail"],
    ["/forum/posts/demo-kafka/edit", "forum-edit"],
  ];
  for (const [path, name] of cases) {
    assert.equal(resolveAppRoute(path).name, name);
    assert.equal(isInternalAppPath(path), true);
  }
  assert.equal(resolveAppRoute("/unknown"), null);
  assert.equal(isInternalAppPath("/forum/posts/%2F"), false);
});
test("titles follow the selected course or discussion without depending on the DOM", () => {
  assert.ok(
    getPageTitle({ name: "learn" }, { courseTitle: "Java course" }).startsWith("Java course"),
  );
  assert.ok(
    getPageTitle({ name: "forum-detail" }, { postTitle: "Kafka question" }).startsWith(
      "Kafka question",
    ),
  );
  assert.ok(getPageTitle({ name: "course-detail" }).includes("E-Hub"));
});

test("admin routes expose only approved sections and course/user detail routes", () => {
  assert.deepEqual(resolveAppRoute("/admin/"), {
    name: "admin",
    section: "dashboard",
    id: undefined,
  });
  assert.equal(resolveAppRoute("/admin/courses/new").id, "new");
  assert.equal(resolveAppRoute("/admin/users/user-linh").section, "users");
  for (const section of [
    "categories",
    "media",
    "taxonomy",
    "orders",
    "refunds",
    "notifications",
    "settings",
  ]) {
    assert.equal(resolveAppRoute(`/admin/${section}`).name, "admin");
    assert.equal(resolveAppRoute(`/admin/${section}/unsupported`), null);
  }
  for (const path of [
    "/admin/audit",
    "/admin/moderation",
    "/admin/courses/a/b",
    "/admin/courses/%2F",
  ])
    assert.equal(resolveAppRoute(path), null);
});
