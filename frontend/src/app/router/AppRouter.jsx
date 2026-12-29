import { lazy, Suspense, useEffect, useRef } from "react";
import LoadingScreen from "@/components/ui/LoadingScreen.jsx";
import useDemoWorkspace from "@/app/providers/useDemoWorkspace.js";
import useForumWorkspace from "@/app/providers/useForumWorkspace.js";
const ProfilePage = lazy(() => import("@/features/auth/pages/ProfilePage.jsx"));
const HomePage = lazy(() => import("@/features/home/pages/HomePage.jsx"));
const CoursesPage = lazy(() => import("@/features/courses/pages/CoursesPage.jsx"));
const CourseDetailPage = lazy(() => import("@/features/courses/pages/CourseDetailPage.jsx"));
const LiveCheckoutPage = lazy(() => import("@/features/checkout/pages/LiveCheckoutPage.jsx"));
const CheckoutPage = lazy(() => import("@/features/checkout/pages/CheckoutPage.jsx"));
const PaymentConfirmationPage = lazy(
  () => import("@/features/checkout/pages/PaymentConfirmationPage.jsx"),
);
const DatabaseCoursePage = lazy(() => import("@/features/courses/pages/DatabaseCoursePage.jsx"));
const LearningPage = lazy(() => import("@/features/learning/pages/LearningPage.jsx"));
const ForumPage = lazy(() => import("@/features/forum/pages/ForumPage.jsx"));
const ForumComposePage = lazy(() => import("@/features/forum/pages/ForumComposePage.jsx"));
const ForumDetailPage = lazy(() => import("@/features/forum/pages/ForumDetailPage.jsx"));
import AdminAccess from "@/features/admin/components/AdminAccess.jsx";
const AdminPage = lazy(() => import("@/features/admin/pages/AdminPage.jsx"));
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
export default function AppRouter({ route, course, location, navigate, onOpenAuth, catalog, session }) {
  const baseWorkspace = useDemoWorkspace();
  const workspace = useForumWorkspace(baseWorkspace, session);
  const props = { workspace, catalog, session, onNavigate: navigate, onOpenAuth };
  let page;
  if (import.meta.env?.PROD && (route.name === "payment-confirmation" ||
      (["checkout","learn","course-detail"].includes(route.name) &&
        !/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(route.id)))) {
    return <main className="home-container"><h1>Không tìm thấy nội dung</h1><a href="/courses">Xem danh sách khóa học</a></main>;
  }
  switch (route.name) {
    case "profile":
      page = <ProfilePage key={session.user?.id} navigate={navigate} session={session} onOpenAuth={onOpenAuth} />;
      break;
    case "admin":
      page = (
        <AdminAccess session={session} onOpenAuth={onOpenAuth}>
          <AdminPage
            key={session.user?.id}
            section={route.section}
            id={route.id}
            navigate={navigate}
            session={session}
          />
        </AdminAccess>
      );
      break;
    case "courses":
      page = <CoursesPage {...props} search={location.search} />;
      break;
    case "course-detail":
      if (/^[0-9a-f-]{36}$/i.test(route.id)) {
        page = <DatabaseCoursePage key={route.id} id={route.id} {...props} />;
        break;
      }
      page = <CourseDetailPage key={route.id} {...props} course={course} />;
      break;
    case "live-checkout":
    case "payment-return": {
      const orderId = new URLSearchParams(location.search).get("orderId");
      page = <LiveCheckoutPage key={orderId || route.name} {...props} orderId={orderId} />;
      break;
    }
    case "checkout":
      page = /^[0-9a-f-]{36}$/i.test(route.id)
        ? <LiveCheckoutPage key={route.id} {...props} courseId={route.id} />
        : <CheckoutPage key={route.id} {...props} course={course} />;
      break;
    case "payment-confirmation":
      page = <PaymentConfirmationPage key={route.id} {...props} course={course} />;
      break;
    case "learn":
      if (/^[0-9a-f-]{36}$/i.test(route.id)) {
        page = <DatabaseCoursePage key={route.id} id={route.id} learning hash={location.hash} {...props} />;
        break;
      }
      page = <LearningPage key={route.id} {...props} course={course} search={location.search} />;
      break;
    case "forum":
      page = <ForumPage {...props} search={location.search} />;
      break;
    case "forum-compose":
    case "forum-edit":
      page = workspace.loading ? <LoadingScreen /> : <ForumComposePage key={route.id || "new"} {...props} postId={route.id} />;
      break;
    case "forum-detail":
      page = workspace.loading ? <LoadingScreen /> : <ForumDetailPage key={route.id} {...props} postId={route.id} />;
      break;
    default:
      page = <HomePage {...props} onBrowseCourses={() => navigate("/courses")} />;
  }
  return (
    <RouteFocus key={route.name === "admin" ? "admin" : location.pathname} pathname={location.pathname}>
      <Suspense fallback={<LoadingScreen />}>{page}</Suspense>
    </RouteFocus>
  );
}


