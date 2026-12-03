import { Link, NavLink } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { Button } from "@/components/ui/button";
import { LogoMark } from "@/components/common/LogoMark";

// Amazon Cognito hosted UI domain of the user pool (same default as the backend UserInfo URI).
const COGNITO_DOMAIN =
  (import.meta.env.VITE_COGNITO_DOMAIN as string | undefined)?.trim() ||
  "https://eu-west-1xekcrone6.auth.eu-west-1.amazoncognito.com";

// Navigation bar: Spruce with Oat text. The page you are on is white, bold and underlined in Carrot;
// other links turn white on hover. Carrot is used only for the underline and the bar, because small
// Carrot text on Spruce is just 3.3:1. Focus outlines are white so they show on the dark bar.
const NAV_LINK_BASE =
  "rounded-sm text-sm underline-offset-8 decoration-2 decoration-highlight " +
  "focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white";

function navLinkClass({ isActive }: { isActive: boolean }): string {
  return isActive
    ? `${NAV_LINK_BASE} font-semibold text-white underline`
    : `${NAV_LINK_BASE} text-dark-foreground/85 hover:text-white hover:underline`;
}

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
    <nav className="border-b-4 border-highlight bg-dark text-dark-foreground shadow-sm">
      <div className="container mx-auto px-4 py-3 flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
        <Link
          to="/"
          className="flex items-center gap-3 rounded-sm focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white"
        >
          <LogoMark variant="dark" className="h-10 w-10" />
          <span className="flex flex-col">
            <span className="text-xl font-bold leading-tight text-white">Last Plate</span>
            <span className="text-xs text-dark-foreground/75">Food Rescue Platform</span>
          </span>
        </Link>
        <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
          {auth.isAuthenticated ? (
            <>
              <NavLink to="/organisations/dashboard" className={navLinkClass}>
                My Organisation
              </NavLink>
              <NavLink to="/donations/my-listings" className={navLinkClass}>
                My Listings
              </NavLink>
              <NavLink to="/requests/my" className={navLinkClass}>
                My Requests
              </NavLink>
              <NavLink to="/handovers" className={navLinkClass}>
                Handovers
              </NavLink>
              <NavLink to="/impact" className={navLinkClass}>
                Impact
              </NavLink>
              <NavLink to="/reports/my" className={navLinkClass}>
                Reports
              </NavLink>
              <NavLink to="/admin/trust" className={navLinkClass}>
                Trust &amp; Safety
              </NavLink>
              {/* "end": /donations/my-listings is its own link, so Browse Food is active only on /donations */}
              <NavLink to="/donations" end className={navLinkClass}>
                Browse Food
              </NavLink>
              <NavLink to="/admin/organisations" className={navLinkClass}>
                Admin
              </NavLink>
              <Button
                variant="outline"
                size="sm"
                className="border-dark-foreground/70 bg-transparent text-dark-foreground shadow-none hover:bg-dark-foreground/10 hover:text-dark-foreground focus-visible:ring-white focus-visible:ring-offset-dark"
                onClick={() => void handleSignOut()}
              >
                Sign Out
              </Button>
            </>
          ) : (
            <Link to="/login">
              <Button variant="secondary" size="sm" className="focus-visible:ring-white focus-visible:ring-offset-dark">
                Sign In
              </Button>
            </Link>
          )}
        </div>
      </div>
    </nav>
  );
}
