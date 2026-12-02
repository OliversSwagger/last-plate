import { createBrowserRouter } from "react-router-dom";
import { AppLayout } from "@/components/layout/AppLayout";
import { ProtectedRoute } from "@/components/common/ProtectedRoute";
import { HealthCheck } from "@/features/health/HealthCheck";
import { LoginPage } from "@/features/authentication/LoginPage";
import { AuthCallbackPage } from "@/features/authentication/AuthCallbackPage";
import { RegisterOrganisationPage } from "@/features/organisations/RegisterOrganisationPage";
import { OrganisationDashboardPage } from "@/features/organisations/OrganisationDashboardPage";
import { SubmitVerificationPage } from "@/features/organisations/SubmitVerificationPage";
import { AdminOrganisationListPage } from "@/features/organisations/admin/AdminOrganisationListPage";
import { AdminOrganisationDetailPage } from "@/features/organisations/admin/AdminOrganisationDetailPage";
import { CreateFoodListingPage } from "@/features/donations/CreateFoodListingPage";
import { EditFoodListingPage } from "@/features/donations/EditFoodListingPage";
import { MyListingsPage } from "@/features/donations/MyListingsPage";
import { FoodListingDetailPage } from "@/features/donations/FoodListingDetailPage";
import { BrowseFoodPage } from "@/features/discovery/BrowseFoodPage";
import { MyRequestsPage } from "@/features/requests/MyRequestsPage";
import { IncomingRequestsPage } from "@/features/requests/IncomingRequestsPage";
import { MyHandoversPage } from "@/features/handovers/MyHandoversPage";
import { SubmitReportPage } from "@/features/reporting/SubmitReportPage";
import { MyReportsPage } from "@/features/reporting/MyReportsPage";
import { ImpactReportPage } from "@/features/reporting/ImpactReportPage";
import { AdminTrustPage } from "@/features/administration/AdminTrustPage";

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <LoginPage />,
  },
  {
    path: "/auth/callback",
    element: <AuthCallbackPage />,
  },
  {
    path: "/",
    element: <AppLayout />,
    children: [
      {
        index: true,
        element: <HealthCheck />,
      },
      // Protected routes
      {
        element: <ProtectedRoute />,
        children: [
          { path: "organisations/new", element: <RegisterOrganisationPage /> },
          { path: "organisations/dashboard", element: <OrganisationDashboardPage /> },
          { path: "organisations/verify", element: <SubmitVerificationPage /> },
          { path: "admin/organisations", element: <AdminOrganisationListPage /> },
          { path: "admin/organisations/:id", element: <AdminOrganisationDetailPage /> },
          // Food listings
          { path: "donations/new", element: <CreateFoodListingPage /> },
          { path: "donations/my-listings", element: <MyListingsPage /> },
          { path: "donations/:id/edit", element: <EditFoodListingPage /> },
          { path: "donations/:id", element: <FoodListingDetailPage /> },
          { path: "donations", element: <BrowseFoodPage /> },
          { path: "requests/my", element: <MyRequestsPage /> },
          { path: "requests/incoming/:listingId", element: <IncomingRequestsPage /> },
          { path: "handovers", element: <MyHandoversPage /> },
          { path: "reports/new", element: <SubmitReportPage /> },
          { path: "reports/my", element: <MyReportsPage /> },
          { path: "impact", element: <ImpactReportPage /> },
          { path: "admin/trust", element: <AdminTrustPage /> },
        ],
      },
    ],
  },
]);
