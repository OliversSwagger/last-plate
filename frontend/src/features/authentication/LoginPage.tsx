import { useAuth } from "react-oidc-context";
import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { Button } from "@/components/ui/button";
import { LogoMark } from "@/components/common/LogoMark";

export function LoginPage() {
  const auth = useAuth();
  const navigate = useNavigate();

  // Already signed in — go to dashboard
  useEffect(() => {
    if (auth.isAuthenticated) {
      navigate("/organisations/dashboard", { replace: true });
    }
  }, [auth.isAuthenticated, navigate]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-background px-4">
      <div className="w-full max-w-md rounded-lg border border-t-4 border-t-highlight bg-card p-8 shadow-sm text-center">
        <LogoMark variant="light" className="mx-auto mb-3 h-16 w-16" />
        <h1 className="text-3xl font-bold text-gray-900 mb-2">Last Plate</h1>
        <p className="text-gray-500 mb-8">Food Rescue Platform</p>
        <Button
          className="w-full"
          onClick={() => auth.signinRedirect()}
          disabled={auth.isLoading}
        >
          {auth.isLoading ? "Loading…" : "Sign in to Last Plate"}
        </Button>
        {auth.error && (
          <p className="mt-4 text-sm text-red-600">{auth.error.message}</p>
        )}
        <p className="mt-4 text-sm text-gray-500">
          New users: sign in to create your account via Cognito.
        </p>
      </div>
    </div>
  );
}
