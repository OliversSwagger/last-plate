import { useAuth } from "react-oidc-context";
import { Navigate, Outlet } from "react-router-dom";

/**
 * Redirects unauthenticated users to /login.
 * Shows a loading state while auth is initialising.
 */
export function ProtectedRoute() {
  const auth = useAuth();

  if (auth.isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center">
        <p className="text-gray-500">Loading…</p>
      </div>
    );
  }

  if (!auth.isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return <Outlet />;
}
