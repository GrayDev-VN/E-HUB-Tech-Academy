import { useCallback, useRef, useState } from "react";

export default function useFeedback() {
  const [notification, setNotification] = useState(null);
  const nextId = useRef(0);
  const notify = useCallback((message) => {
    nextId.current += 1;
    setNotification({ ...message, id: nextId.current });
  }, []);
  const dismiss = useCallback(() => setNotification(null), []);
  return { notification, notify, dismiss };
}
