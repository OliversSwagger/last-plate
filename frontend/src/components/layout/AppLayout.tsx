import { Outlet } from "react-router-dom";
import { Navigation } from "./Navigation";
import { AttributionNotice } from "@/components/common/AttributionNotice";

/**
 * Root application layout.
 * Renders the navigation bar, an Outlet for nested route content and a footer. The footer carries
 * the Amazon Location data-source notice so that users always have it in view, in addition to the
 * notice next to each address search.
 */
export function AppLayout() {
  return (
    <div className="min-h-screen bg-background text-foreground flex flex-col">
      <Navigation />
      <main className="container mx-auto px-4 py-8 flex-1">
        <Outlet />
      </main>
      {/* Ink footer. AttributionNotice has fixed light-surface colours, so they are overridden here. */}
      <footer className="border-t-2 border-highlight bg-ink px-4 py-4 text-dark-foreground [&_a:hover]:text-white [&_a]:text-highlight [&_p]:text-dark-foreground/80">
        <div className="container mx-auto">
          <AttributionNotice />
        </div>
      </footer>
    </div>
  );
}
