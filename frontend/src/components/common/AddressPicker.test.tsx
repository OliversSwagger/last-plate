import { useState } from "react";
import { render, screen, fireEvent, waitFor, within } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { AddressPicker } from "./AddressPicker";
import { geocodingService } from "@/services/api/geocodingService";
import type { AddressCandidate } from "@/types/geocoding";

vi.mock("@/services/api/geocodingService");

function candidate(overrides: Partial<AddressCandidate> = {}): AddressCandidate {
  return {
    label: "12 Long Street, Cape Town, 8001, South Africa",
    latitude: -33.9226,
    longitude: 18.4198,
    matchScore: 0.97,
    placeType: "PointAddress",
    locality: "Cape Town",
    postalCode: "8001",
    lowConfidence: false,
    ...overrides,
  };
}

interface HarnessProps {
  onConfirm?: (c: AddressCandidate) => void;
  onReset?: () => void;
}

/** Holds the state a real parent would hold. */
function Harness({ onConfirm = () => {}, onReset = () => {} }: HarnessProps) {
  const [query, setQuery] = useState("");
  const [confirmedLabel, setConfirmedLabel] = useState<string | null>(null);
  return (
    <AddressPicker
      purpose="LISTING_LOCATION"
      inputId="address"
      inputLabel="Address"
      query={query}
      onQueryChange={setQuery}
      onConfirm={(c) => {
        setConfirmedLabel(c.label);
        onConfirm(c);
      }}
      onReset={() => {
        setConfirmedLabel(null);
        onReset();
      }}
      confirmedLabel={confirmedLabel}
    />
  );
}

function renderPicker(props: HarnessProps = {}) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={queryClient}>
      <Harness {...props} />
    </QueryClientProvider>
  );
}

function type(value: string) {
  fireEvent.change(screen.getByLabelText("Address"), { target: { value } });
}

describe("AddressPicker", () => {
  beforeEach(() => {
    vi.mocked(geocodingService.search).mockReset();
    vi.mocked(geocodingService.search).mockResolvedValue({ candidates: [candidate()] });
  });

  it("does not search while the user types", () => {
    renderPicker();

    type("12");
    type("12 Long");
    type("12 Long Street");

    expect(geocodingService.search).not.toHaveBeenCalled();
  });

  it("searches once per click with the typed address and the purpose", async () => {
    renderPicker();
    type("  12 Long Street  ");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));

    await screen.findByText("12 Long Street, Cape Town, 8001, South Africa");
    expect(geocodingService.search).toHaveBeenCalledTimes(1);
    expect(geocodingService.search).toHaveBeenCalledWith("12 Long Street", "LISTING_LOCATION");
  });

  it("disables the search button while the address is blank", () => {
    renderPicker();

    expect(screen.getByRole("button", { name: "Find address" })).toBeDisabled();
    type("   ");
    expect(screen.getByRole("button", { name: "Find address" })).toBeDisabled();
    type("12 Long Street");
    expect(screen.getByRole("button", { name: "Find address" })).toBeEnabled();
  });

  it("searches on Enter without submitting a surrounding form", async () => {
    renderPicker();
    type("12 Long Street");

    const notPrevented = fireEvent.keyDown(screen.getByLabelText("Address"), { key: "Enter" });

    expect(notPrevented).toBe(false); // preventDefault was called, so a parent form is not submitted
    await waitFor(() => expect(geocodingService.search).toHaveBeenCalledTimes(1));
  });

  it("warns about a low confidence candidate and not about a good one", async () => {
    vi.mocked(geocodingService.search).mockResolvedValue({
      candidates: [
        candidate({ label: "Good match", lowConfidence: false }),
        candidate({ label: "Weak match", lowConfidence: true, placeType: "Locality" }),
      ],
    });
    renderPicker();
    type("somewhere");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));

    const items = await screen.findAllByRole("listitem");
    expect(items).toHaveLength(2);
    expect(within(items[0]).queryByText(/Low confidence match/)).not.toBeInTheDocument();
    expect(within(items[1]).getByText(/Low confidence match/)).toBeInTheDocument();
  });

  it("reports the chosen candidate and shows the confirmed state", async () => {
    const onConfirm = vi.fn();
    renderPicker({ onConfirm });
    type("12 Long Street");
    fireEvent.click(screen.getByRole("button", { name: "Find address" }));
    await screen.findByText("12 Long Street, Cape Town, 8001, South Africa");

    fireEvent.click(screen.getByRole("button", { name: "Use this location" }));

    expect(onConfirm).toHaveBeenCalledWith(expect.objectContaining({ latitude: -33.9226, longitude: 18.4198 }));
    expect(screen.getByText(/Location confirmed: 12 Long Street/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Use this location" })).not.toBeInTheDocument();
  });

  it("drops the confirmed location when the address is edited afterwards", async () => {
    const onReset = vi.fn();
    renderPicker({ onReset });
    type("12 Long Street");
    fireEvent.click(screen.getByRole("button", { name: "Find address" }));
    await screen.findByText("12 Long Street, Cape Town, 8001, South Africa");
    fireEvent.click(screen.getByRole("button", { name: "Use this location" }));
    expect(screen.getByText(/Location confirmed/)).toBeInTheDocument();

    type("14 Long Street");

    expect(onReset).toHaveBeenCalledTimes(1);
    expect(screen.queryByText(/Location confirmed/)).not.toBeInTheDocument();
  });

  it("shows a helpful message when nothing matches", async () => {
    vi.mocked(geocodingService.search).mockResolvedValue({ candidates: [] });
    renderPicker();
    type("zzzz");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));

    expect(await screen.findByText(/No matching address found/)).toBeInTheDocument();
  });

  it("shows the server's message when address search is unavailable", async () => {
    vi.mocked(geocodingService.search).mockRejectedValue(
      new Error("Address search is temporarily unavailable. You can still save the listing and confirm the location later.")
    );
    renderPicker();
    type("12 Long Street");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));

    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("Address search is temporarily unavailable");
  });

  it("shows the Amazon Location attribution notice with a link", () => {
    renderPicker();

    expect(screen.getByText(/Address search uses Amazon Location Service/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Data sources and attribution/ })).toHaveAttribute(
      "href",
      "https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html"
    );
  });
});
