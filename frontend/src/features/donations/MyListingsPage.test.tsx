import { render, screen, waitFor, within, fireEvent } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { MyListingsPage } from "./MyListingsPage";
import { foodListingService } from "@/services/api/foodListingService";
import type { FoodListing } from "@/types/foodListing";

vi.mock("@/services/api/foodListingService");

function listing(overrides: Partial<FoodListing>): FoodListing {
  return {
    id: "listing-1",
    organisationId: "org-1",
    title: "Surplus bread",
    description: null,
    category: "BAKERY",
    quantityAvailable: 10,
    quantityReserved: 0,
    quantityRemaining: 10,
    unitOfMeasurement: "loaves",
    preparationDate: null,
    useByDate: null,
    storageRequirements: null,
    allergens: null,
    collectionDeadline: "2030-06-01T10:00:00Z",
    locationCity: "Cape Town",
    locationCountry: "South Africa",
    deliveryArrangement: "COLLECTION",
    deliveryFeeRands: null,
    status: "DRAFT",
    requestable: false,
    createdAt: "2026-12-01T10:00:00Z",
    updatedAt: "2026-12-01T10:00:00Z",
    locationConfirmed: false,
    ...overrides,
  };
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>
        <MyListingsPage />
      </MemoryRouter>
    </QueryClientProvider>
  );
}

/** The card (a div) that contains the given listing title. */
function cardFor(title: string): HTMLElement {
  const heading = screen.getByRole("heading", { name: title });
  return heading.closest("div.rounded-lg") as HTMLElement;
}

describe("MyListingsPage location confirmation (U-04)", () => {
  beforeEach(() => {
    vi.mocked(foodListingService.getMyListings).mockReset();
  });

  it("flags a draft without a confirmed location and disables Publish with a reason", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "a", title: "Unconfirmed draft", status: "DRAFT", locationConfirmed: false }),
    ]);
    renderPage();

    await waitFor(() => expect(screen.getByText("Unconfirmed draft")).toBeInTheDocument());
    const card = cardFor("Unconfirmed draft");
    expect(within(card).getByText("Location not confirmed")).toBeInTheDocument();
    expect(within(card).getByRole("button", { name: "Publish" })).toBeDisabled();
    expect(within(card).getByText(/Confirm the collection location before publishing/)).toBeInTheDocument();
    expect(within(card).getByRole("button", { name: "Confirm location" })).toBeInTheDocument();
  });

  it("allows Publish for a draft whose location is confirmed", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "b", title: "Confirmed draft", status: "DRAFT", locationConfirmed: true }),
    ]);
    renderPage();

    await waitFor(() => expect(screen.getByText("Confirmed draft")).toBeInTheDocument());
    const card = cardFor("Confirmed draft");
    expect(within(card).queryByText("Location not confirmed")).not.toBeInTheDocument();
    expect(within(card).getByRole("button", { name: "Publish" })).toBeEnabled();
    expect(within(card).getByRole("button", { name: "Edit" })).toBeInTheDocument();
  });

  it("flags an already published listing that has no confirmed location and offers to confirm it", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "c", title: "Old published", status: "AVAILABLE", locationConfirmed: false }),
    ]);
    renderPage();

    await waitFor(() => expect(screen.getByText("Old published")).toBeInTheDocument());
    const card = cardFor("Old published");
    expect(within(card).getByText("Location not confirmed")).toBeInTheDocument();
    expect(within(card).getByRole("button", { name: "Withdraw" })).toBeEnabled();
    expect(within(card).getByRole("button", { name: "Confirm location" })).toBeInTheDocument();
    expect(within(card).queryByRole("button", { name: "Publish" })).not.toBeInTheDocument();
  });

  it("links the confirm action to the edit page of that listing", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "abc-123", title: "Link test", status: "DRAFT", locationConfirmed: false }),
    ]);
    renderPage();

    await waitFor(() => expect(screen.getByText("Link test")).toBeInTheDocument());
    const link = within(cardFor("Link test")).getByRole("link", { name: "Confirm location" });
    expect(link).toHaveAttribute("href", "/donations/abc-123/edit");
  });

  it("does not offer editing or location warnings for withdrawn listings", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "d", title: "Withdrawn one", status: "WITHDRAWN", locationConfirmed: false }),
    ]);
    renderPage();

    await waitFor(() => expect(screen.getByText("Withdrawn one")).toBeInTheDocument());
    const card = cardFor("Withdrawn one");
    expect(within(card).queryByText("Location not confirmed")).not.toBeInTheDocument();
    expect(within(card).queryByRole("link", { name: "Edit" })).not.toBeInTheDocument();
  });

  it("shows the server's reason when publishing is refused", async () => {
    vi.mocked(foodListingService.getMyListings).mockResolvedValue([
      listing({ id: "e", title: "Publish refused", status: "DRAFT", locationConfirmed: true }),
    ]);
    vi.mocked(foodListingService.publish).mockRejectedValue(
      new Error("Confirm the collection location before publishing this listing: e")
    );
    renderPage();
    await waitFor(() => expect(screen.getByText("Publish refused")).toBeInTheDocument());

    fireEvent.click(within(cardFor("Publish refused")).getByRole("button", { name: "Publish" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Confirm the collection location");
  });
});
