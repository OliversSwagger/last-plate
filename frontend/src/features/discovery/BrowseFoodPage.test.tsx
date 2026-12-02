import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { MemoryRouter } from "react-router-dom";
import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { BrowseFoodPage } from "./BrowseFoodPage";
import { discoveryService } from "@/services/api/discoveryService";
import { geocodingService } from "@/services/api/geocodingService";
import { foodListingService } from "@/services/api/foodListingService";
import type { DiscoveryListing, DiscoveryPage } from "@/types/discovery";

vi.mock("@/services/api/discoveryService");
vi.mock("@/services/api/geocodingService");

function listing(overrides: Partial<DiscoveryListing>): DiscoveryListing {
  return {
    id: "l-1",
    title: "Surplus bread",
    category: "BAKERY",
    quantityRemaining: 12,
    unitOfMeasurement: "loaves",
    collectionDeadline: "2030-06-01T10:00:00Z",
    locationCity: "Cape Town",
    deliveryArrangement: "COLLECTION",
    deliveryFeeRands: null,
    distanceKm: null,
    ...overrides,
  };
}

function page(content: DiscoveryListing[], totalPages = 1): DiscoveryPage {
  return { content, page: 0, size: 20, totalElements: content.length, totalPages };
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter>
        <BrowseFoodPage />
      </MemoryRouter>
    </QueryClientProvider>
  );
}

function lastSearchParams() {
  const calls = vi.mocked(discoveryService.search).mock.calls;
  return calls[calls.length - 1][0];
}

/** Makes the browser report a position (or an error) when "Use my location" is pressed. */
function stubGeolocation(result: "granted" | "denied" | "missing") {
  if (result === "missing") {
    Object.defineProperty(navigator, "geolocation", { value: undefined, configurable: true });
    return;
  }
  Object.defineProperty(navigator, "geolocation", {
    configurable: true,
    value: {
      getCurrentPosition: vi.fn((success: PositionCallback, failure?: PositionErrorCallback | null) => {
        if (result === "granted") {
          success({ coords: { latitude: -33.9, longitude: 18.4 } } as GeolocationPosition);
        } else if (failure) {
          failure({ code: 1, message: "denied" } as GeolocationPositionError);
        }
      }),
    },
  });
}

describe("BrowseFoodPage", () => {
  beforeEach(() => {
    vi.mocked(discoveryService.search).mockReset();
    vi.mocked(discoveryService.search).mockResolvedValue(page([listing({})]));
    vi.mocked(geocodingService.search).mockReset();
    vi.mocked(geocodingService.search).mockResolvedValue({
      candidates: [
        {
          label: "12 Long Street, Cape Town, 8001, South Africa",
          latitude: -33.9226,
          longitude: 18.4198,
          matchScore: 0.97,
          placeType: "PointAddress",
          locality: "Cape Town",
          postalCode: "8001",
          lowConfidence: false,
        },
      ],
    });
  });

  afterEach(() => {
    Object.defineProperty(navigator, "geolocation", { value: undefined, configurable: true });
  });

  // ── U-11: only the discovery endpoint is used ────────────────────────

  it("uses the discovery service and no longer has the retired general browse call (U-11)", async () => {
    renderPage();

    await waitFor(() => expect(discoveryService.search).toHaveBeenCalled());
    expect("getAvailable" in foodListingService).toBe(false);
    // A first load is a plain browse: no origin, no radius
    expect(lastSearchParams()).toEqual({ page: 0 });
  });

  // ── U-05: use my location ────────────────────────────────────────────

  it("searches near the device location with the default radius (U-05)", async () => {
    stubGeolocation("granted");
    renderPage();

    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));

    await waitFor(() =>
      expect(lastSearchParams()).toEqual(expect.objectContaining({ lat: -33.9, lon: 18.4, radiusKm: 25 }))
    );
    expect(screen.getByText(/Searching near: My location/)).toBeInTheDocument();
  });

  it("applies a chosen radius and the filters to the search (U-05)", async () => {
    stubGeolocation("granted");
    renderPage();
    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));
    await screen.findByLabelText("Radius");

    fireEvent.change(screen.getByLabelText("Radius"), { target: { value: "50" } });
    fireEvent.click(screen.getByRole("button", { name: "Bakery" }));
    fireEvent.change(screen.getByLabelText("Delivery"), { target: { value: "FREE_DELIVERY" } });

    await waitFor(() =>
      expect(lastSearchParams()).toEqual(
        expect.objectContaining({
          lat: -33.9,
          lon: 18.4,
          radiusKm: 50,
          category: "BAKERY",
          delivery: "FREE_DELIVERY",
          page: 0,
        })
      )
    );
  });

  it("returns to a plain browse when the location is cleared", async () => {
    stubGeolocation("granted");
    renderPage();
    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));
    await screen.findByText(/Searching near: My location/);

    fireEvent.click(screen.getByRole("button", { name: "Clear location" }));

    await waitFor(() => expect(lastSearchParams()).toEqual({ page: 0 }));
    expect(screen.queryByText(/Searching near/)).not.toBeInTheDocument();
  });

  // ── U-06: typed origin, one geocode call per click ───────────────────

  it("looks up a typed address once per click and never during the search itself (U-06)", async () => {
    renderPage();
    await waitFor(() => expect(discoveryService.search).toHaveBeenCalled());

    fireEvent.change(screen.getByLabelText("Or search near an address"), { target: { value: "12 Long Street" } });
    expect(geocodingService.search).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));
    await screen.findByText("12 Long Street, Cape Town, 8001, South Africa");
    expect(geocodingService.search).toHaveBeenCalledTimes(1);
    expect(geocodingService.search).toHaveBeenCalledWith("12 Long Street", "SEARCH_ORIGIN");

    fireEvent.click(screen.getByRole("button", { name: "Use this location" }));
    await waitFor(() =>
      expect(lastSearchParams()).toEqual(expect.objectContaining({ lat: -33.9226, lon: 18.4198, radiusKm: 25 }))
    );

    // Changing the radius or a filter searches again, but does not look up the address again
    fireEvent.change(screen.getByLabelText("Radius"), { target: { value: "10" } });
    await waitFor(() => expect(lastSearchParams()).toEqual(expect.objectContaining({ radiusKm: 10 })));
    expect(geocodingService.search).toHaveBeenCalledTimes(1);
  });

  it("drops a typed origin when the address text is edited afterwards", async () => {
    renderPage();
    fireEvent.change(screen.getByLabelText("Or search near an address"), { target: { value: "12 Long Street" } });
    fireEvent.click(screen.getByRole("button", { name: "Find address" }));
    await screen.findByText("12 Long Street, Cape Town, 8001, South Africa");
    fireEvent.click(screen.getByRole("button", { name: "Use this location" }));
    await screen.findByText(/Searching near: 12 Long Street/);

    fireEvent.change(screen.getByLabelText("Or search near an address"), { target: { value: "14 Long Street" } });

    await waitFor(() => expect(lastSearchParams()).toEqual({ page: 0 }));
  });

  // ── U-07: distance display ───────────────────────────────────────────

  it("shows whole-kilometre distances and 'under 1 km' (U-07)", async () => {
    vi.mocked(discoveryService.search).mockResolvedValue(
      page([
        listing({ id: "a", title: "Three km away", distanceKm: 3 }),
        listing({ id: "b", title: "Very close", distanceKm: 0 }),
      ])
    );
    renderPage();

    expect(await screen.findByText(/3 km away/)).toBeInTheDocument();
    expect(screen.getByText(/Under 1 km away/)).toBeInTheDocument();
  });

  it("shows no distance for a browse without an origin (U-07)", async () => {
    renderPage();

    await screen.findByText("Surplus bread");
    expect(screen.queryByText(/km away/)).not.toBeInTheDocument();
  });

  it("never shows an exact address or coordinates on a result", async () => {
    renderPage();

    await screen.findByText("Surplus bread");
    expect(screen.queryByText(/-33\./)).not.toBeInTheDocument();
    expect(screen.queryByText(/Private/i)).not.toBeInTheDocument();
  });

  // ── U-08: loading, empty, error ──────────────────────────────────────

  it("shows a loading state while results are fetched (U-08)", () => {
    vi.mocked(discoveryService.search).mockReturnValue(new Promise<DiscoveryPage>(() => {}));
    renderPage();

    expect(screen.getByText("Loading…")).toBeInTheDocument();
  });

  it("shows an empty state, and suggests a wider radius when searching near a location (U-08)", async () => {
    vi.mocked(discoveryService.search).mockResolvedValue(page([]));
    stubGeolocation("granted");
    renderPage();
    expect(await screen.findByText("No food donations match your search.")).toBeInTheDocument();
    expect(screen.queryByText("Try a wider radius.")).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));

    expect(await screen.findByText("Try a wider radius.")).toBeInTheDocument();
  });

  it("shows an error message when the search fails (U-08)", async () => {
    vi.mocked(discoveryService.search).mockRejectedValue(new Error("Radius must be between 1 and 100 km"));
    renderPage();

    expect(await screen.findByRole("alert")).toHaveTextContent("Radius must be between 1 and 100 km");
  });

  // ── U-09: geolocation denied ─────────────────────────────────────────

  it("explains a denied location and keeps the typed address option available (U-09)", async () => {
    stubGeolocation("denied");
    renderPage();

    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));

    expect(await screen.findByText(/could not get your location/)).toBeInTheDocument();
    expect(screen.getByLabelText("Or search near an address")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Find address" })).toBeInTheDocument();
    // The browse keeps working without an origin
    expect(lastSearchParams()).toEqual({ page: 0 });
  });

  it("explains a browser without geolocation support (U-09)", async () => {
    stubGeolocation("missing");
    renderPage();

    fireEvent.click(screen.getByRole("button", { name: "Use my location" }));

    expect(await screen.findByText(/could not get your location/)).toBeInTheDocument();
  });

  // ── Attribution and paging ───────────────────────────────────────────

  it("shows the Amazon Location attribution notice by the address search (U-10)", async () => {
    renderPage();

    await waitFor(() => expect(discoveryService.search).toHaveBeenCalled());
    expect(screen.getByText(/Address search uses Amazon Location Service/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Data sources and attribution/ })).toBeInTheDocument();
  });

  it("pages through results", async () => {
    vi.mocked(discoveryService.search).mockResolvedValue(page([listing({})], 3));
    renderPage();
    await screen.findByText("Page 1 of 3");
    expect(screen.getByRole("button", { name: "Previous" })).toBeDisabled();

    fireEvent.click(screen.getByRole("button", { name: "Next" }));

    await waitFor(() => expect(lastSearchParams()).toEqual({ page: 1 }));
  });
});
