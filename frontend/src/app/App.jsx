import { useEffect } from "react";
import AppRouter from "./router/AppRouter.jsx";
import { getPageTitle, resolveAppRoute } from "./router/routes.js";
import useAppNavigation from "./router/useAppNavigation.js";
import AuthModal from "./auth/AuthModal.jsx";
import useAuthDialog from "./auth/useAuthDialog.js";
import useDemoWorkspace from "./providers/useDemoWorkspace.js";
import { getCourseById } from "@/services/courseService.js";
export default function App() {
  const navigation = useAppNavigation();
  const auth = useAuthDialog(navigation.replace);
  const workspace = useDemoWorkspace();
  const route = resolveAppRoute(navigation.location.pathname) || { name: "home" };
  const course = getCourseById(route.id);
  const title = getPageTitle(route, {
    courseTitle: course?.title,
    postTitle: workspace.posts.find((post) => post.id === route.id)?.title,
  });
  useEffect(() => {
    if (auth.view === "home") document.title = title;
  }, [auth.view, title]);
  if (auth.view === "reset-password") return <AuthModal controller={auth} />;
  return (
    <div onClick={navigation.handleLinkClick}>
      <AppRouter
        route={route}
        course={course}
        location={navigation.location}
        navigate={navigation.navigate}
        onOpenAuth={auth.show}
      />
      <AuthModal controller={auth} />
    </div>
  );
}
