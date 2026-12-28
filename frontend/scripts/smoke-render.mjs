import { createServer } from "vite";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import assert from "node:assert/strict";
import { forumTags, forumTopics } from "../src/mocks/forum.js";
const server = await createServer({ server: { middlewareMode: true }, appType: "custom" });
try {
  const { getCourses } = await server.ssrLoadModule("/src/services/courseService.js");
  const { createInitialDemoState } = await server.ssrLoadModule(
    "/src/app/providers/demoWorkspaceReducer.js",
  );
  const workspace = createInitialDemoState();
  const shared = {
    workspace: { ...workspace, topics: forumTopics, tags: forumTags, loading: false, loadReplies: async () => {} },
    search: "",
    onNavigate() {},
    onOpenAuth() {},
    session: { checking: false, token: "", user: null },
  };
  const { DiscussionView } = await server.ssrLoadModule("/src/components/discussion/DiscussionThread.jsx");
  function renderComments(role, authorRole, own = false) {
    const author = { id: own ? "viewer" : "other", role: authorRole, name: "An", initials: "A" };
    const reply = {
      id: "reply", scope: "course", targetId: "lesson", author,
      content: "Câu hỏi", createdAt: "2026-01-01T00:00:00Z", editedByAdmin: !own,
    };
    return renderToStaticMarkup(createElement(DiscussionView, {
      scope: "course", targetId: "lesson", remote: true,
      workspace: { replies: [reply], currentUser: { id: "viewer", role } },
    }));
  }
  const moderation = renderComments("ADMIN", "LEARNER");
  assert.match(moderation, /Gửi bình luận/);
  assert.match(moderation, /Trả lời/);
  assert.match(moderation, /Sửa bình luận của An/);
  assert.match(moderation, /Quản trị viên đã chỉnh sửa/);
  assert.doesNotMatch(moderation, /Xóa bình luận/);
  assert.doesNotMatch(renderComments("ADMIN", "ADMIN"), /Sửa bình luận|Xóa bình luận/);
  assert.doesNotMatch(renderComments("LEARNER", "LEARNER"), /Sửa bình luận|Xóa bình luận/);
  assert.match(renderComments("ADMIN", "ADMIN", true), /Xóa bình luận của bạn/);

  const course = getCourses()[0];
  const catalog = {
    categories: [{ slug: "frontend", name: "Frontend Engineering" }],
    courses: Array.from({ length: 7 }, (_, index) => ({
      ...course,
      id: "test-" + index,
      title: "React " + index,
      category: "frontend",
      categoryName: "Frontend Engineering",
      price: index ? 0 : 119000,
      type: index ? "FREE" : "PAID",
    })),
  };
  const cases = [
    ["home", "HomePage", { catalog, onBrowseCourses() {} }],
    ["courses", "CoursesPage", { catalog, search: "?categoryId=frontend&priceType=PAID" }],
    ["home", "HomePage", { onBrowseCourses() {} }],
    ["courses", "CoursesPage", {}],
    ["courses", "CourseDetailPage", { course }],
    ["courses", "CourseDetailPage", {}],
    ["checkout", "CheckoutPage", { course }],
    ["checkout", "CheckoutPage", { course: getCourses().find((item) => item.price === 0) }],
    ["checkout", "PaymentConfirmationPage", { course }],
    ["learning", "LearningPage", { course }],
    ["learning", "LearningPage", {}],
    ["forum", "ForumPage", {}],
    ["forum", "ForumComposePage", {}],
    ["forum", "ForumComposePage", { postId: "demo-docker-network" }],
    ["forum", "ForumComposePage", { postId: "demo-kafka" }],
    ["forum", "ForumDetailPage", { postId: "demo-kafka" }],
    ["forum", "ForumDetailPage", { postId: "missing" }],
    ["auth", "LoginPage", {}],
    ["auth", "RegisterPage", {}],
    ["auth", "ForgotPasswordPage", {}],
    ["auth", "ResetPasswordPage", { isPreview: true }],
  ];
  const adminSession = { token: "render-test", user: { displayName: "Admin test" } };
  for (const section of [
    "dashboard",
    "categories",
    "courses",
    "media",
    "taxonomy",
    "users",
    "orders",
    "refunds",
    "notifications",
    "settings",
  ])
    cases.push(["admin", "AdminPage", { section, session: adminSession }]);
  for (const [section, id] of [
    ["courses", "new"],
    ["courses", "course-java"],
    ["courses", "missing"],
    ["users", "user-linh"],
    ["users", "missing"],
  ])
    cases.push(["admin", "AdminPage", { section, id, session: adminSession }]);
  for (const [feature, page, props] of cases) {
    const { default: Page } = await server.ssrLoadModule(
      `/src/features/${feature}/pages/${page}.jsx`,
    );
    const html = renderToStaticMarkup(createElement(Page, { ...shared, ...props }));
    assert.ok(
      html.includes("<h1") || (page === "AdminPage" && html.includes("Đang tải dữ liệu quản trị")),
      `${page} must include its page heading.`,
    );
    if (props.catalog && page === "HomePage") {
      assert.match(html, /Xem thêm 1 khóa học/);
      assert.ok(html.includes("journey.ts"));
      assert.ok(!html.includes("courses.sql"));
      assert.equal(html.match(/aria-label="Xem nhanh React /g)?.length, 6);
    }
    if (props.catalog && page === "CoursesPage") {
      assert.match(html, /Bỏ bộ lọc Frontend Engineering/);
      assert.match(html, /Bỏ bộ lọc Trả phí/);
      assert.match(html, /aria-label="Xem nhanh React 0"/);
      assert.doesNotMatch(html, /aria-label="Xem nhanh React [1-6]"/);
    }
    assert.ok(!html.includes(">undefined<"), `${page} renders undefined content.`);
  }
  console.log(`Render checks passed: ${cases.length} screens and state variants.`);
} finally {
  await server.close();
}
