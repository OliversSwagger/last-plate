import { Link } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { Button } from "@/components/ui/button";

// Amazon Cognito hosted UI domain of the user pool (same default as the backend UserInfo URI).
const COGNITO_DOMAIN =
  (import.meta.env.VITE_COGNITO_DOMAIN as string | undefined)?.trim() ||
  "https://eu-west-1xekcrone6.auth.eu-west-1.amazoncognito.com";

export function Navigation() {
  const auth = useAuth();

  /**
   * Cognito does not implement OIDC RP-initiated logout (id_token_hint / post_logout_redirect_uri),
   * which is what auth.signoutRedirect() sends, so it lands on the Cognito login page and the
   * Cognito session stays alive. Cognito's own /logout endpoint needs client_id and logout_uri,
   * and logout_uri must be listed under "Allowed sign-out URLs" on the app client.
   */
  const handleSignOut = async () => {
    const clientId = auth.settings?.client_id;
    if (!clientId) {
      // Local development bypass has no Cognito session, so there is nothing to end at Cognito
      await auth.signoutRedirect();
      return;
    }
    const logoutUri =
      (import.meta.env.VITE_COGNITO_LOGOUT_URI as string | undefined)?.trim() || window.location.origin;
    // Forget the tokens held in this browser first, then end the Cognito session
    await auth.removeUser();
    window.location.assign(
      `${COGNITO_DOMAIN}/logout?client_id=${encodeURIComponent(clientId)}` +
        `&logout_uri=${encodeURIComponent(logoutUri)}`
    );
  };

  return (
    <nav className="bg-white shadow-sm border-b border-gray-200">
      <div className="container mx-auto px-4 py-3 flex items-center justify-between">
        <Link to="/" className="flex flex-col">
          <span className="text-xl font-bold text-gray-900">Last Plate</span>
          <span className="text-xs text-gray-500">Food Rescue Platform</span>
        </Link>
        <div className="flex items-center gap-3">
          {auth.isAuthenticated ? (
            <>
              <Link to="/organisations/dashboard" className="text-sm text-gray-600 hover:text-gray-900">
                My Organisation
              </Link>
              <Link to="/donations/my-listings" className="text-sm text-gray-600 hover:text-gray-900">
                My Listings
              </Link>
              <Link to="/requests/my" className="text-sm text-gray-600 hover:text-gray-900">
                My Requests
              </Link>
              <Link to="/handovers" className="text-sm text-gray-600 hover:text-gray-900">
                Handovers
              </Link>
              <Link to="/impact" className="text-sm text-gray-600 hover:text-gray-900">
                Impact
              </Link>
              <Link to="/reports/my" className="text-sm text-gray-600 hover:text-gray-900">
                Reports
              </Link>
              <Link to="/admin/trust" className="text-sm text-gray-600 hover:text-gray-900">
                Trust &amp; Safety
              </Link>
              <Link to="/donations" className="text-sm text-gray-600 hover:text-gray-900">
                Browse Food
              </Link>
              <Link to="/admin/organisations" className="text-sm text-gray-600 hover:text-gray-900">
                Admin
              </Link>
              <Button
                variant="outline"
                size="sm"
                onClick={() => void handleSignOut()}
              >
                Sign Out
              </Button>
            </>
          ) : (
            <Link to="/login">
              <Button size="sm">Sign In</Button>
            </Link>
          )}
        </div>
      </div>
    </nav>
  );
}
