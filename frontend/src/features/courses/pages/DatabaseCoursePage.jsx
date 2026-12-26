import { useEffect, useState } from "react";
import { request } from "@/services/liveApi.js";
import LiveCoursePage from "./LiveCoursePage.jsx";

export default function DatabaseCoursePage({ id, ...props }) {
  const [result, setResult] = useState({ loading: true });
  useEffect(() => {
    const controller = new AbortController();
    request(`/courses/${id}`, { signal: controller.signal })
      .then(course => { if (!controller.signal.aborted) setResult({ course }); })
      .catch(error => { if (!controller.signal.aborted) setResult({ error: error.message }); });
    return () => controller.abort();
  }, [id]);
  return <LiveCoursePage {...props} course={result.course} catalog={result} />;
}
