import { describe, it, expect, vi, beforeEach } from "vitest";
import { apiRequest } from "./client";
import { buildDiscoveryQuery, discoveryService } from "./discoveryService";
import { geocodingService } from "./geocodingService";
import { foodListingService } from "./foodListingService";

vi.mock("./client", () => ({ apiRequest: vi.fn() }));

describe("discoveryService", () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(apiRequest).mockResolvedValue({});
  });

  it("calls the consumer discovery endpoint, not the retired general browse endpoint (U-11)", async () => {
    await discoveryService.search({ page: 0 });

    expect(apiRequest).toHaveBeenCalledTimes(1);
    const path = vi.mocked(apiRequest).mock.calls[0][0];
    expect(path.startsWith("/discovery/food-listings")).toBe(true);
    expect(path).not.toMatch(/^\/food-listings/);
  });

  it("sends only the parameters that are set", () => {
    expect(buildDiscoveryQuery({})).toBe("");
    expect(buildDiscoveryQuery({ page: 0 })).toBe("?page=0");
    expect(
      buildDiscoveryQuery({
        lat: -33.9249,
        lon: 18.4241,
        radiusKm: 10,
        category: "BAKERY",
        delivery: "FREE_DELIVERY",
        collectBefore: "2030-06-01T10:00:00.000Z",
        page: 2,
        size: 20,
      })
    ).toBe(
      "?lat=-33.9249&lon=18.4241&radiusKm=10&category=BAKERY&delivery=FREE_DELIVERY" +
        "&collectBefore=2030-06-01T10%3A00%3A00.000Z&page=2&size=20"
    );
  });

  it("keeps zero values such as page 0 and latitude 0", () => {
    expect(buildDiscoveryQuery({ page: 0, lat: 0, lon: 0 })).toBe("?lat=0&lon=0&page=0");
  });

  it("no longer exposes a general browse call on the listing service (U-11)", () => {
    expect("getAvailable" in foodListingService).toBe(false);
  });
});

describe("geocodingService", () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(apiRequest).mockResolvedValue({ candidates: [] });
  });

  it("posts the address and purpose to the backend, never to a provider directly", async () => {
    await geocodingService.search("12 Long Street", "LISTING_LOCATION");

    expect(apiRequest).toHaveBeenCalledWith("/geocoding/addresses/search", {
      method: "POST",
      body: JSON.stringify({ query: "12 Long Street", purpose: "LISTING_LOCATION" }),
    });
  });
});
