import { Link } from "react-router-dom";
import { useAuth } from "react-oidc-context";
import { Button } from "@/components/ui/button";

/**
 * Landing page shown at "/". Explains what Last Plate is for and how it works,
 * and points the visitor to the next sensible step.
 */
export function HomePage() {
  const auth = useAuth();

  return (
    <div className="mx-auto max-w-4xl space-y-10 py-6">
      <section className="space-y-4 rounded-xl border-b-4 border-highlight bg-dark px-6 py-10 text-dark-foreground shadow-sm sm:px-10">
        <h1 className="text-3xl font-bold text-white">
          Surplus food, shared with the <span className="text-highlight">people who need it</span>
        </h1>
        <p className="text-lg text-dark-foreground/90">
          Last Plate is a food rescue platform. It connects organisations that have surplus,
          edible food (restaurants, supermarkets, bakeries, caterers, farms and distributors)
          with soup kitchens and community feeding organisations that can put it to use.
        </p>
        <div className="flex flex-wrap gap-3 pt-2">
          {auth.isAuthenticated ? (
            <>
              <Link to="/organisations/dashboard">
                <Button variant="secondary" className="focus-visible:ring-white focus-visible:ring-offset-dark">
                  My Organisation
                </Button>
              </Link>
              <Link to="/donations">
                <Button
                  variant="outline"
                  className="border-dark-foreground/70 bg-transparent text-dark-foreground shadow-none hover:bg-dark-foreground/10 hover:text-dark-foreground focus-visible:ring-white focus-visible:ring-offset-dark"
                >
                  Browse available food
                </Button>
              </Link>
            </>
          ) : (
            <Link to="/login">
              <Button variant="secondary" className="focus-visible:ring-white focus-visible:ring-offset-dark">
                Sign in or create an account
              </Button>
            </Link>
          )}
        </div>
      </section>

      <section className="grid gap-4 md:grid-cols-2">
        <div className="rounded-lg border bg-white p-5 shadow-sm">
          <h2 className="text-lg font-semibold text-gray-900">If you have surplus food</h2>
          <p className="mt-2 text-gray-700">
            Register as a <strong>Service Provider</strong>. Once your organisation is approved you
            can list what is available, with quantities, a collection deadline and whether
            collection or delivery is offered. You decide which requests to approve.
          </p>
        </div>
        <div className="rounded-lg border bg-white p-5 shadow-sm">
          <h2 className="text-lg font-semibold text-gray-900">If you feed people in need</h2>
          <p className="mt-2 text-gray-700">
            Register as a <strong>Service Consumer</strong>. Once approved you can find nearby
            donations, request the quantity you can use, and arrange collection or delivery with
            the provider.
          </p>
        </div>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900">How it works</h2>
        <ol className="list-decimal space-y-2 pl-6 text-gray-700">
          <li>
            An organisation registers and submits its details. A platform administrator reviews
            and approves it before it can donate or request food.
          </li>
          <li>An approved provider lists surplus food.</li>
          <li>An approved consumer finds nearby listings and requests a quantity.</li>
          <li>
            The provider approves the request. The approved quantity is reserved, so the same
            food cannot be promised twice.
          </li>
          <li>
            The collection address is shared only with the approved consumer, after the request
            is approved.
          </li>
          <li>
            When the food changes hands, both organisations confirm the quantity, and the
            donation is recorded.
          </li>
        </ol>
      </section>

      <section className="rounded-lg border border-l-4 border-l-secondary bg-card p-5">
        <h2 className="text-lg font-semibold text-gray-900">Good to know</h2>
        <ul className="mt-2 list-disc space-y-1 pl-6 text-gray-700">
          <li>Last Plate does not process payments. Any delivery fee is agreed on the platform and paid directly between the organisations.</li>
          <li>Problems with a donation can be reported to the platform administrators.</li>
          <li>The Impact page shows how much food has actually been handed over.</li>
        </ul>
      </section>
    </div>
  );
}
