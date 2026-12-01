import { useEffect } from "react";
import { useAuth } from "react-oidc-context";
import { tokenStore } from "@/services/auth/authService";

/**
 * Keeps the token store in sync with react-oidc-context auth state.
 * Rendered inside AuthProvider so useAuth() is available.
 * Has no visual output.
 */
export function AppTokenSync() {
  const auth = useAuth();

  useEffect(() => {
    tokenStore.set(auth.user?.access_token ?? null);
  }, [auth.user]);

  return null;
}
