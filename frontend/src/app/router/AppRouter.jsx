import { lazy, Suspense, useEffect, useRef } from "react";
import LoadingScreen from "@/components/ui/LoadingScreen.jsx";
import useForumWorkspace from "@/features/forum/hooks/useForumWorkspace.js";
import useDemoWorkspace from "@/app/providers/useDemoWorkspace.js";
const HomePage = lazy(() => import("@/features/home/pages/HomePage.jsx"));
const CoursesPage = lazy(() => import("@/features/courses/pages/CoursesPage.jsx"));
const CourseDetailPage = lazy(() => import("@/features/courses/pages/CourseDetailPage.jsx"));
const CheckoutPage = lazy(() => import("@/features/checkout/pages/CheckoutPage.jsx"));
const PaymentConfirmationPage = lazy(
  () => import("@/features/checkout/pages/PaymentConfirmationPage.jsx"),
);
const LearningPage = lazy(() => import("@/features/learning/pages/LearningPage.jsx"));
const ForumPage = lazy(() => import("@/features/forum/pages/ForumPage.jsx"));
const ForumComposePage = lazy(() => import("@/features/forum/pages/ForumComposePage.jsx"));
const ForumDetailPage = lazy(() => import("@/features/forum/pages/ForumDetailPage.jsx"));
function RouteFocus({ children, pathname }) {
  const container = useRef(null);
  useEffect(() => {
    const element = container.current;
    let done = false;
    function focusHeading() {
      const heading = element?.querySelector("main h1");
      if (!heading || done) return;
      done = true;
      heading.tabIndex = -1;
      heading.focus({ preventScroll: true });
    }
    const observer = new MutationObserver(focusHeading);
    if (element) observer.observe(element, { childList: true, subtree: true });
    focusHeading();
    return () => observer.disconnect();
  }, [pathname]);
  return <div ref={container}>{children}</div>;
}
export default function AppRouter({ route, course, location, navigate, onOpenAuth }) {
  const demo = useDemoWorkspace();
  const workspace = useForumWorkspace(route, location.search, demo);
  if (workspace.loading) return <LoadingScreen />;
  if (workspace.error)
    return (
      <div className="workspace-empty" role="alert">
        {workspace.error}
        <a href="/forum">Về diễn đàn</a>
      </div>
    );
  const props = { workspace, onNavigate: navigate, onOpenAuth };
  let page;
  switch (route.name) {
    case "courses":
      page = <CoursesPage {...props} search={location.search} />;
      break;
    case "course-detail":
      page = <CourseDetailPage key={route.id} {...props} course={course} />;
      break;
    case "checkout":
      page = <CheckoutPage key={route.id} {...props} course={course} />;
      break;
    case "payment-confirmation":
      page = <PaymentConfirmationPage key={route.id} {...props} course={course} />;
      break;
    case "learn":
      page = <LearningPage key={route.id} {...props} course={course} search={location.search} />;
      break;
    case "forum":
      page = <ForumPage {...props} search={location.search} />;
      break;
    case "forum-compose":
    case "forum-edit":
      page = <ForumComposePage key={route.id || "new"} {...props} postId={route.id} />;
      break;
    case "forum-detail":
      page = <ForumDetailPage key={route.id} {...props} postId={route.id} />;
      break;
    default:
      page = <HomePage onOpenAuth={onOpenAuth} onBrowseCourses={() => navigate("/courses")} />;
  }
  return (
    <RouteFocus key={location.pathname} pathname={location.pathname}>
      <Suspense fallback={<LoadingScreen />}>{page}</Suspense>
    </RouteFocus>
  );
}
