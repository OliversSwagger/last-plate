import { Link } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { Button } from "@/components/ui/button";

export function Navigation() {
  const auth = useAuth();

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
                onClick={() => auth.signoutRedirect()}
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
