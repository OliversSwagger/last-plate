import { tokenStore } from "@/services/auth/authService";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "/api/v1";

/**
 * LOCAL DEVELOPMENT ONLY. Returns the header that tells a backend running with the 'local' profile
 * which user to act as. It is only ever produced by the Vite dev server (import.meta.env.DEV is
 * true) and only when VITE_DEV_USER_EMAIL is set. In a production build import.meta.env.DEV is
 * replaced with false at build time, so this code and the header name are removed from the bundle.
 * A production backend ignores the header in any case: it authenticates with Cognito tokens only.
 */
function devUserHeader(): Record<string, string> {
  if (import.meta.env.DEV) {
    const email = (import.meta.env.VITE_DEV_USER_EMAIL as string | undefined)?.trim();
    if (email) {
      return { "X-Dev-User-Email": email };
    }
  }
  return {};
}

export async function apiRequest<T>(
  endpoint: string,
  options?: RequestInit
): Promise<T> {
  const url = `${API_BASE_URL}${endpoint}`;

  const token = tokenStore.get();
  const authHeader = token ? { Authorization: `Bearer ${token}` } : {};

  const response = await fetch(url, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...authHeader,
      ...devUserHeader(),
      ...options?.headers,
    },
  });

  if (response.status === 401) {
    // Token expired — react-oidc-context will handle re-auth on next user action
    throw new Error("Session expired. Please sign in again.");
  }

  if (!response.ok) {
    const errorBody = await response.json().catch(() => ({}));
    const message =
      (errorBody as { message?: string }).message ||
      `Request failed with status ${response.status}`;
    throw new Error(message);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}
