import { useEffect, useState } from "react";
import AppRouter from "./router/AppRouter.jsx";
import { getPageTitle, resolveAppRoute } from "./router/routes.js";
import useAppNavigation from "./router/useAppNavigation.js";
import AuthModal from "./auth/AuthModal.jsx";
import useSession from "./auth/useSession.js";
import useAuthDialog from "./auth/useAuthDialog.js";
import { listAll } from "@/services/liveApi.js";
import SupportLauncher from "@/components/layout/SupportLauncher.jsx";
import ChatbotLauncher from "@/features/chatbot/components/ChatbotLauncher.jsx";
export default function App() {
  const navigation = useAppNavigation();
  const session = useSession();
  const auth = useAuthDialog(navigation);
  const route = resolveAppRoute(auth.background.pathname) || { name: "home" };
  const [catalog, setCatalog] = useState({ loading: true, courses: [], categories: [], error: "" });
  useEffect(() => {
    const controller = new AbortController();
    Promise.all([
      listAll("/courses", { signal: controller.signal }),
      listAll("/categories", { signal: controller.signal }),
    ])
      .then(([courses, categories]) => {
        if (controller.signal.aborted) return;
        const slugs = new Map(categories.map(({ id, slug }) => [id, slug]));
        setCatalog({
          loading: false,
          courses: courses.map((course) => ({ ...course, category: slugs.get(course.categoryId) })),
          categories,
          error: "",
        });
      })
      .catch((error) => {
        if (!controller.signal.aborted) setCatalog({ loading: false, courses: [], categories: [], error: error.message });
      });
    return () => controller.abort();
  }, []);
  const course = catalog.courses.find((item) => item.id === route.id);
  const title = getPageTitle(route, {
    courseTitle: course?.title,
  });
  useEffect(() => {
    if (auth.view === "home") document.title = title;
  }, [auth.view, title]);
  if (auth.view === "reset-password") return <AuthModal controller={auth} session={session} navigate={navigation.navigate} />;
  return (
    <div onClick={navigation.handleLinkClick}>
      <AppRouter
        route={route}
        session={session}
        course={course}
        catalog={catalog}
        location={auth.background}
        navigate={navigation.navigate}
        onOpenAuth={auth.show}
      />
      <AuthModal controller={auth} session={session} navigate={navigation.navigate} />
      {!navigation.location.pathname.startsWith("/admin") && auth.view === "home" && (
        <>
          <SupportLauncher user={session.user} />
          <ChatbotLauncher key={session.user?.id ?? "guest"} />
        </>
      )}
    </div>
  );
}
