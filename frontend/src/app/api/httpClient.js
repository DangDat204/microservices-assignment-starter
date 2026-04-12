import { getState } from "../state/store.js";

export function createHttpClient(logger) {
  function authHeaders(json = false) {
    const state = getState();
    const baseHeaders = state.token ? { Authorization: `Bearer ${state.token}` } : {};
    if (json) {
      baseHeaders["Content-Type"] = "application/json";
    }
    return baseHeaders;
  }

  async function request(path, options = {}) {
    const state = getState();
    const authRequest = path.startsWith("/api/auth");
    const primaryBase = state.apiBase;
    const fallbackBase = authRequest ? state.authBase : null;

    async function doFetch(baseUrl) {
      return fetch(`${baseUrl}${path}`, {
        ...options,
        headers: {
          ...(options.headers || {}),
          ...authHeaders(options.json)
        }
      });
    }

    let res;
    try {
      res = await doFetch(primaryBase);
    } catch (_err) {
      if (!fallbackBase) {
        throw new Error(`Cannot reach ${primaryBase}. Check gateway service and API Base URL.`);
      }

      try {
        res = await doFetch(fallbackBase);
        logger.info(`Auth fallback in use: ${fallbackBase}`);
      } catch (_fallbackErr) {
        throw new Error(`Cannot reach ${primaryBase} or ${fallbackBase}. Check your backend services.`);
      }
    }

    if (!res.ok && fallbackBase && res.status >= 500) {
      try {
        const fallbackRes = await doFetch(fallbackBase);
        if (fallbackRes.ok) {
          res = fallbackRes;
          logger.info(`Auth fallback in use: ${fallbackBase}`);
        }
      } catch (_fallbackErr) {
        // Keep original response.
      }
    }

    const text = await res.text();
    let body = null;
    try {
      body = text ? JSON.parse(text) : null;
    } catch {
      body = { raw: text };
    }

    if (!res.ok) {
      const message = body?.message || body?.error || `HTTP ${res.status}`;
      throw new Error(message);
    }

    return body;
  }

  return { request };
}
