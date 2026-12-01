import { render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi } from "vitest";
import { OrganisationDashboardPage } from "./OrganisationDashboardPage";
import { organisationService } from "@/services/api/organisationService";
import type { Organisation } from "@/types/organisation";

vi.mock("@/services/api/organisationService");

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>
        <OrganisationDashboardPage />
      </MemoryRouter>
    </QueryClientProvider>
  );
}

function makeOrg(status: Organisation["status"]): Organisation {
  return {
    id: "org-1",
    name: "Test Kitchen",
    description: null,
    platformRole: "SERVICE_CONSUMER",
    status,
    contactEmail: "test@kitchen.co.za",
    contactPhone: null,
    addressLine1: null,
    addressLine2: null,
    city: "Cape Town",
    country: "South Africa",
    createdAt: "2026-11-26T10:00:00Z",
    verification: null,
  };
}

describe("OrganisationDashboardPage", () => {
  it("shows submit verification call-to-action for PENDING_VERIFICATION", async () => {
    vi.mocked(organisationService.getMyOrganisation).mockResolvedValue(makeOrg("PENDING_VERIFICATION"));
    renderPage();
    await waitFor(() => {
      expect(screen.getByText("Test Kitchen")).toBeInTheDocument();
      expect(screen.getByText("Submit Verification Information")).toBeInTheDocument();
    });
  });

  it("shows approved status for APPROVED organisations", async () => {
    vi.mocked(organisationService.getMyOrganisation).mockResolvedValue(makeOrg("APPROVED"));
    renderPage();
    await waitFor(() => {
      expect(screen.getByText("Approved")).toBeInTheDocument();
    });
  });

  it("shows register link when user has no organisation", async () => {
    vi.mocked(organisationService.getMyOrganisation).mockRejectedValue(
      new Error("User has no associated organisation")
    );
    renderPage();
    await waitFor(() => {
      expect(screen.getByText("Register an Organisation")).toBeInTheDocument();
    });
  });

  it("shows more info required call-to-action", async () => {
    vi.mocked(organisationService.getMyOrganisation).mockResolvedValue(makeOrg("MORE_INFO_REQUIRED"));
    renderPage();
    await waitFor(() => {
      expect(screen.getByText("Submit Verification Information")).toBeInTheDocument();
    });
  });
});
