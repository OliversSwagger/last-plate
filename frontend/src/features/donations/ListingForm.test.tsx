import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { ListingForm, type ListingFormProps } from "./ListingForm";
import { geocodingService } from "@/services/api/geocodingService";
import type { AddressCandidate } from "@/types/geocoding";

vi.mock("@/services/api/geocodingService");

const GOOD_CANDIDATE: AddressCandidate = {
  label: "12 Long Street, Cape Town, 8001, South Africa",
  latitude: -33.9226,
  longitude: 18.4198,
  matchScore: 0.97,
  placeType: "PointAddress",
  locality: "Cape Town",
  postalCode: "8001",
  lowConfidence: false,
};

function renderForm(props: Partial<ListingFormProps> = {}) {
  const onSubmit = vi.fn();
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={queryClient}>
      <ListingForm
        mode="create"
        submitLabel="Save as Draft"
        pendingLabel="Saving…"
        isPending={false}
        onSubmit={onSubmit}
        onCancel={() => {}}
        {...props}
      />
    </QueryClientProvider>
  );
  return { onSubmit };
}

function fillRequiredFields() {
  fireEvent.change(screen.getByLabelText("Title *"), { target: { value: "Surplus bread" } });
  fireEvent.change(screen.getByLabelText("Collection Deadline *"), { target: { value: "2030-06-01T10:00" } });
  fireEvent.change(screen.getByLabelText("City *"), { target: { value: "Cape Town" } });
}

function typeAddress(value: string) {
  fireEvent.change(screen.getByLabelText(/Exact Collection Address/), { target: { value } });
}

async function findAndConfirmAddress(address: string) {
  typeAddress(address);
  fireEvent.click(screen.getByRole("button", { name: "Find address" }));
  await screen.findByText(GOOD_CANDIDATE.label);
  fireEvent.click(screen.getByRole("button", { name: "Use this location" }));
}

describe("ListingForm", () => {
  beforeEach(() => {
    vi.mocked(geocodingService.search).mockReset();
    vi.mocked(geocodingService.search).mockResolvedValue({ candidates: [GOOD_CANDIDATE] });
  });

  it("sends the confirmed coordinates with the listing (U-01)", async () => {
    const { onSubmit } = renderForm();
    fillRequiredFields();

    await findAndConfirmAddress("12 Long Street, Cape Town");
    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1));
    expect(onSubmit.mock.calls[0][0]).toMatchObject({
      title: "Surplus bread",
      exactAddress: "12 Long Street, Cape Town",
      latitude: -33.9226,
      longitude: 18.4198,
    });
    expect(geocodingService.search).toHaveBeenCalledTimes(1);
    expect(geocodingService.search).toHaveBeenCalledWith("12 Long Street, Cape Town", "LISTING_LOCATION");
  });

  it("does not geocode when the form is saved", async () => {
    const { onSubmit } = renderForm();
    fillRequiredFields();
    typeAddress("12 Long Street, Cape Town");

    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1));
    expect(geocodingService.search).not.toHaveBeenCalled();
  });

  it("saves a draft without coordinates when no address was confirmed", async () => {
    const { onSubmit } = renderForm();
    fillRequiredFields();
    typeAddress("12 Long Street, Cape Town");

    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1));
    const payload = onSubmit.mock.calls[0][0];
    expect(payload).not.toHaveProperty("latitude");
    expect(payload).not.toHaveProperty("longitude");
    expect(screen.getByText(/Location not confirmed/)).toBeInTheDocument();
  });

  it("still saves when address search is unavailable (U-03)", async () => {
    vi.mocked(geocodingService.search).mockRejectedValue(
      new Error("Address search is temporarily unavailable. You can still save the listing and confirm the location later.")
    );
    const { onSubmit } = renderForm();
    fillRequiredFields();
    typeAddress("12 Long Street, Cape Town");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("temporarily unavailable");
    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1));
    expect(onSubmit.mock.calls[0][0]).not.toHaveProperty("latitude");
  });

  it("drops the confirmed coordinates when the address is changed afterwards", async () => {
    const { onSubmit } = renderForm();
    fillRequiredFields();
    await findAndConfirmAddress("12 Long Street, Cape Town");
    expect(screen.getByText(/Location confirmed/)).toBeInTheDocument();

    typeAddress("99 Different Road, Cape Town");
    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1));
    const payload = onSubmit.mock.calls[0][0];
    expect(payload.exactAddress).toBe("99 Different Road, Cape Town");
    expect(payload).not.toHaveProperty("latitude");
    expect(payload).not.toHaveProperty("longitude");
  });

  it("warns about a low confidence candidate before it is used (U-02)", async () => {
    vi.mocked(geocodingService.search).mockResolvedValue({
      candidates: [{ ...GOOD_CANDIDATE, label: "Long Street, Cape Town", lowConfidence: true, placeType: "Street" }],
    });
    renderForm();
    typeAddress("Long Street");

    fireEvent.click(screen.getByRole("button", { name: "Find address" }));

    expect(await screen.findByText(/Low confidence match/)).toBeInTheDocument();
  });

  it("shows the Amazon Location attribution notice next to the address field (U-10)", () => {
    renderForm();

    expect(screen.getByText(/Address search uses Amazon Location Service/)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /Data sources and attribution/ })).toHaveAttribute(
      "href",
      "https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html"
    );
  });

  it("does not submit when required fields are missing", async () => {
    const { onSubmit } = renderForm();

    fireEvent.click(screen.getByRole("button", { name: "Save as Draft" }));

    expect(await screen.findByText("Title is required")).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("requires the exact address to be entered again when editing", async () => {
    const { onSubmit } = renderForm({
      mode: "edit",
      submitLabel: "Save Changes",
      initialValues: {
        title: "Surplus bread",
        collectionDeadline: "2030-06-01T10:00",
        locationCity: "Cape Town",
        exactAddress: "",
      },
    });

    fireEvent.click(screen.getByRole("button", { name: "Save Changes" }));

    expect(await screen.findByText("Enter the exact collection address again")).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
    expect(screen.getByText(/The exact address is not shown after saving/)).toBeInTheDocument();
  });

  it("keeps a confirmed location notice when editing a listing that already has one", () => {
    renderForm({ mode: "edit", locationCurrentlyConfirmed: true, submitLabel: "Save Changes" });

    expect(screen.getByText(/already has a confirmed location/)).toBeInTheDocument();
  });
});
