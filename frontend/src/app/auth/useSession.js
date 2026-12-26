import { useCallback, useEffect, useState } from "react";
import { readAccessToken, refreshAccessToken, request, storeAccessToken } from "@/services/liveApi.js";

export default function useSession() {
  const [token, setToken] = useState(readAccessToken);
  const [verified, setVerified] = useState(null);
  const [retryCount, setRetryCount] = useState(0);
  const [restoring, setRestoring] = useState(!readAccessToken());

  const clear = useCallback(() => {
    storeAccessToken("");
    setToken("");
    setVerified(null);
    setRestoring(false);
  }, []);

  useEffect(() => {
    const expired = (event) => {
      if (event.detail === readAccessToken()) clear();
    };
    const refreshed = (event) => {
      setToken(event.detail);
      setVerified(null);
      setRestoring(false);
    };
    window.addEventListener("ehub:expired", expired);
    window.addEventListener("ehub:token-refreshed", refreshed);
    return () => {
      window.removeEventListener("ehub:expired", expired);
      window.removeEventListener("ehub:token-refreshed", refreshed);
    };
  }, [clear]);

  useEffect(() => {
    if (token) return;
    let active = true;
    refreshAccessToken()
      .then((restoredToken) => {
        if (active) setToken(restoredToken);
      })
      .catch(() => {})
      .finally(() => {
        if (active) setRestoring(false);
      });
    return () => {
      active = false;
    };
  }, [token]);

  useEffect(() => {
    if (!token) return;
    const controller = new AbortController();
    request("/me", { token, signal: controller.signal })
      .then((user) => {
        if (!controller.signal.aborted) setVerified({ token, user, retryCount });
      })
      .catch((error) => {
        if (!controller.signal.aborted && error.status !== 401) {
          setVerified({ token, error: error.message, retryCount });
        }
      });
    return () => controller.abort();
  }, [token, retryCount]);

  async function login(body) {
    const result = await request("/auth/login", { method: "POST", body });
    storeAccessToken(result.accessToken);
    setVerified(null);
    setRestoring(false);
    setToken(result.accessToken);
    return result.user;
  }

  async function logout() {
    try {
      await request("/auth/logout", { method: "POST", token });
    } catch (error) {
      if (error.status !== 401) throw error;
    }
    clear();
  }

  const current =
    verified?.token === token && verified?.retryCount === retryCount ? verified : null;
  return {
    token,
    user: current?.user,
    error: current?.error,
    checking: restoring || Boolean(token && !current),
    login,
    logout,
    async uploadAvatar(file) {
      const body = new FormData();
      body.append("file", file);
      const user = await request("/me/avatar", { method: "POST", token, body });
      setVerified((previous) => (previous?.token === token ? { ...previous, user } : previous));
    },
    async updateProfile(body, changeCredentials) {
      const user = await request("/me", { method: "PATCH", token, body });
      setVerified((previous) => (previous?.token === token ? { ...previous, user } : previous));
      if (changeCredentials) clear();
      return user;
    },
    clear,
    retry: () => setRetryCount((count) => count + 1),
  };
}