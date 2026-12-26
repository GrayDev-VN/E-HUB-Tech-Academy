const sessionKey = "ehub.accessToken";
let refreshRequest;

export function readAccessToken() {
  return sessionStorage.getItem(sessionKey) || "";
}

export function storeAccessToken(token) {
  if (token) sessionStorage.setItem(sessionKey, token);
  else sessionStorage.removeItem(sessionKey);
}

export function refreshAccessToken() {
  if (refreshRequest) return refreshRequest;
  refreshRequest = (async () => {
    const response = await fetch("/api/v1/auth/refresh", {
      method: "POST",
      headers: { Accept: "application/json" },
      cache: "no-store",
      credentials: "same-origin",
    });
    const payload = await response.json().catch(() => null);
    if (!response.ok || payload?.code !== 1000 || !payload.result?.accessToken) {
      throw Object.assign(new Error(payload?.message || "Phiên đăng nhập đã hết hạn."), {
        status: response.status,
      });
    }
    const token = payload.result.accessToken;
    storeAccessToken(token);
    window.dispatchEvent(new CustomEvent("ehub:token-refreshed", { detail: token }));
    return token;
  })();
  return refreshRequest.finally(() => {
    refreshRequest = null;
  });
}

export async function request(path, options = {}) {
  const { token, body, method = "GET", signal, refreshOnUnauthorized = true } = options;
  const headers = new Headers({ Accept: "application/json" });
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const multipart = body instanceof FormData;
  if (body !== undefined && !multipart) headers.set("Content-Type", "application/json");
  const response = await fetch(`/api/v1${path}`, {
    method,
    headers,
    signal,
    cache: "no-store",
    credentials: "same-origin",
    body: body === undefined || multipart ? body : JSON.stringify(body),
  });
  const payload = await response.json().catch(() => null);
  if (!response.ok || payload?.code !== 1000) {
    if (response.status === 401 && token && refreshOnUnauthorized && !path.startsWith("/auth/")) {
      try {
        const refreshedToken = await refreshAccessToken();
        return request(path, { ...options, token: refreshedToken, refreshOnUnauthorized: false });
      } catch {
        window.dispatchEvent(new CustomEvent("ehub:expired", { detail: token }));
      }
    }
    throw Object.assign(new Error(payload?.message || "Không thể kết nối API E-Hub."), {
      status: response.status,
    });
  }
  return payload.result;
}

export async function listAll(path, options = {}) {
  const rows = [];
  let page = 0;
  let result;
  do {
    const separator = path.includes("?") ? "&" : "?";
    result = await request(`${path}${separator}size=50&page=${page}`, options);
    rows.push(...result.items);
    page += 1;
  } while (page < result.totalPages);
  return rows;
}