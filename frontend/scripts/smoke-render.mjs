import { createServer } from "vite";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import assert from "node:assert/strict";
const server = await createServer({ server: { middlewareMode: true }, appType: "custom" });
try {
  const { getCourses } = await server.ssrLoadModule("/src/services/courseService.js");
  const { createInitialDemoState } = await server.ssrLoadModule(
    "/src/app/providers/demoWorkspaceReducer.js",
  );
  const workspace = createInitialDemoState();
  const shared = { workspace, search: "", onNavigate() {}, onOpenAuth() {} };
  const course = getCourses()[0];
  const cases = [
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
  for (const [feature, page, props] of cases) {
    const { default: Page } = await server.ssrLoadModule(
      `/src/features/${feature}/pages/${page}.jsx`,
    );
    const html = renderToStaticMarkup(createElement(Page, { ...shared, ...props }));
    assert.ok(html.includes("<h1"), `${page} must include its page heading.`);
    assert.ok(!html.includes(">undefined<"), `${page} renders undefined content.`);
  }
  console.log(`Render checks passed: ${cases.length} screens and state variants.`);
} finally {
  await server.close();
}
