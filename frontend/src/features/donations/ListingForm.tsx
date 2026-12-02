import { useState } from "react";
import { AddressPicker } from "@/components/common/AddressPicker";
import { Button } from "@/components/ui/button";
import {
  CATEGORY_LABELS,
  DELIVERY_LABELS,
  type CreateFoodListingRequest,
  type DeliveryArrangement,
  type FoodCategory,
} from "@/types/foodListing";
import type { AddressCandidate } from "@/types/geocoding";

const CATEGORIES = Object.keys(CATEGORY_LABELS) as FoodCategory[];
const DELIVERIES = Object.keys(DELIVERY_LABELS) as DeliveryArrangement[];

const DEFAULT_VALUES: CreateFoodListingRequest = {
  title: "",
  category: "PREPARED_MEALS",
  quantityAvailable: 1,
  unitOfMeasurement: "kg",
  collectionDeadline: "",
  locationCity: "",
  deliveryArrangement: "COLLECTION",
};

export interface ListingFormProps {
  /**
   * create: a new listing. edit: an existing one. The backend never returns the exact address
   * (not even to its owner), so in edit mode it has to be typed again.
   */
  mode: "create" | "edit";
  initialValues?: Partial<CreateFoodListingRequest>;
  /** Edit mode only: whether the listing currently has a confirmed location. */
  locationCurrentlyConfirmed?: boolean;
  submitLabel: string;
  pendingLabel: string;
  isPending: boolean;
  errorMessage?: string | null;
  onSubmit: (payload: CreateFoodListingRequest) => void;
  onCancel: () => void;
}

const inputClass = "w-full rounded-md border border-gray-300 px-3 py-2 text-sm";

/**
 * Create / edit form for a food listing. The exact address is geocoded only when the provider
 * presses "Find address". The position is saved only after the provider picks a candidate, and it
 * is dropped again if the address text is changed afterwards.
 */
export function ListingForm({
  mode,
  initialValues,
  locationCurrentlyConfirmed,
  submitLabel,
  pendingLabel,
  isPending,
  errorMessage,
  onSubmit,
  onCancel,
}: ListingFormProps) {
  const [form, setForm] = useState<CreateFoodListingRequest>({ ...DEFAULT_VALUES, ...initialValues });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [confirmed, setConfirmed] = useState<AddressCandidate | null>(null);

  const set = (field: keyof CreateFoodListingRequest, value: unknown) =>
    setForm((f) => ({ ...f, [field]: value }));

  function confirmLocation(candidate: AddressCandidate) {
    setConfirmed(candidate);
    setForm((f) => ({ ...f, latitude: candidate.latitude, longitude: candidate.longitude }));
  }

  function resetLocation() {
    setConfirmed(null);
    setForm((f) => ({ ...f, latitude: undefined, longitude: undefined }));
  }

  function validate(): boolean {
    const e: Record<string, string> = {};
    if (!form.title.trim()) e.title = "Title is required";
    if (!form.collectionDeadline) e.collectionDeadline = "Collection deadline is required";
    if (!form.locationCity.trim()) e.locationCity = "City is required";
    if (form.quantityAvailable < 1) e.quantityAvailable = "Quantity must be at least 1";
    if (!form.unitOfMeasurement.trim()) e.unitOfMeasurement = "Unit is required";
    if (form.deliveryArrangement === "PAID_DELIVERY" && !form.deliveryFeeRands) {
      e.deliveryFeeRands = "Delivery fee is required for paid delivery";
    }
    if (mode === "edit" && !(form.exactAddress ?? "").trim()) {
      e.exactAddress = "Enter the exact collection address again";
    }
    setErrors(e);
    return Object.keys(e).length === 0;
  }

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!validate()) return;
    // Convert the local datetime string to an ISO instant. Coordinates are sent only when confirmed.
    const payload: CreateFoodListingRequest = {
      ...form,
      collectionDeadline: form.collectionDeadline ? new Date(form.collectionDeadline).toISOString() : "",
    };
    if (!confirmed) {
      delete payload.latitude;
      delete payload.longitude;
    }
    onSubmit(payload);
  }

  const locationConfirmedNow = confirmed !== null;

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      {/* Title */}
      <div>
        <label htmlFor="listing-title" className="block text-sm font-medium text-gray-700 mb-1">Title *</label>
        <input id="listing-title" type="text" value={form.title} onChange={(e) => set("title", e.target.value)}
          className={inputClass} placeholder="e.g. Surplus Bread Loaves" />
        {errors.title && <p className="mt-1 text-sm text-red-600">{errors.title}</p>}
      </div>

      {/* Category */}
      <div>
        <label htmlFor="listing-category" className="block text-sm font-medium text-gray-700 mb-1">Food Category *</label>
        <select id="listing-category" value={form.category} onChange={(e) => set("category", e.target.value as FoodCategory)}
          className={inputClass}>
          {CATEGORIES.map((c) => <option key={c} value={c}>{CATEGORY_LABELS[c]}</option>)}
        </select>
      </div>

      {/* Quantity + Unit */}
      <div className="grid grid-cols-2 gap-4">
        <div>
          <label htmlFor="listing-quantity" className="block text-sm font-medium text-gray-700 mb-1">Quantity Available *</label>
          <input id="listing-quantity" type="number" min={1} value={form.quantityAvailable}
            onChange={(e) => set("quantityAvailable", Number(e.target.value))} className={inputClass} />
          {errors.quantityAvailable && <p className="mt-1 text-sm text-red-600">{errors.quantityAvailable}</p>}
        </div>
        <div>
          <label htmlFor="listing-unit" className="block text-sm font-medium text-gray-700 mb-1">Unit *</label>
          <input id="listing-unit" type="text" value={form.unitOfMeasurement}
            onChange={(e) => set("unitOfMeasurement", e.target.value)}
            className={inputClass} placeholder="kg, loaves, portions…" />
          {errors.unitOfMeasurement && <p className="mt-1 text-sm text-red-600">{errors.unitOfMeasurement}</p>}
        </div>
      </div>

      {/* Description */}
      <div>
        <label htmlFor="listing-description" className="block text-sm font-medium text-gray-700 mb-1">Description</label>
        <textarea id="listing-description" rows={3} value={form.description ?? ""}
          onChange={(e) => set("description", e.target.value)} className={inputClass} />
      </div>

      {/* Dates */}
      <div className="grid grid-cols-2 gap-4">
        <div>
          <label htmlFor="listing-use-by" className="block text-sm font-medium text-gray-700 mb-1">Use-By Date</label>
          <input id="listing-use-by" type="date" value={form.useByDate ?? ""}
            onChange={(e) => set("useByDate", e.target.value)} className={inputClass} />
        </div>
        <div>
          <label htmlFor="listing-deadline" className="block text-sm font-medium text-gray-700 mb-1">Collection Deadline *</label>
          <input id="listing-deadline" type="datetime-local" value={form.collectionDeadline}
            onChange={(e) => set("collectionDeadline", e.target.value)} className={inputClass} />
          {errors.collectionDeadline && <p className="mt-1 text-sm text-red-600">{errors.collectionDeadline}</p>}
        </div>
      </div>

      {/* Storage + Allergens */}
      <div className="grid grid-cols-2 gap-4">
        <div>
          <label htmlFor="listing-storage" className="block text-sm font-medium text-gray-700 mb-1">Storage Requirements</label>
          <input id="listing-storage" type="text" value={form.storageRequirements ?? ""}
            onChange={(e) => set("storageRequirements", e.target.value)}
            className={inputClass} placeholder="e.g. Keep refrigerated" />
        </div>
        <div>
          <label htmlFor="listing-allergens" className="block text-sm font-medium text-gray-700 mb-1">Allergens</label>
          <input id="listing-allergens" type="text" value={form.allergens ?? ""}
            onChange={(e) => set("allergens", e.target.value)}
            className={inputClass} placeholder="e.g. Gluten, Dairy" />
        </div>
      </div>

      {/* Location */}
      <div>
        <label htmlFor="listing-city" className="block text-sm font-medium text-gray-700 mb-1">City *</label>
        <input id="listing-city" type="text" value={form.locationCity}
          onChange={(e) => set("locationCity", e.target.value)} className={inputClass} />
        {errors.locationCity && <p className="mt-1 text-sm text-red-600">{errors.locationCity}</p>}
      </div>

      <div className="space-y-2 rounded-lg border bg-gray-50 p-4">
        <AddressPicker
          purpose="LISTING_LOCATION"
          inputId="listing-address"
          inputLabel={mode === "edit" ? "Exact Collection Address *" : "Exact Collection Address"}
          placeholder="Only shared after request approval"
          query={form.exactAddress ?? ""}
          onQueryChange={(value) => set("exactAddress", value)}
          onConfirm={confirmLocation}
          onReset={resetLocation}
          confirmedLabel={confirmed ? confirmed.label : null}
        />
        {errors.exactAddress && <p className="text-sm text-red-600">{errors.exactAddress}</p>}

        {mode === "edit" && (
          <p className="text-xs text-gray-600">
            The exact address is not shown after saving. Enter it again, then find and confirm it so the
            location is kept. If you change the address and do not confirm it, the saved location is removed.
          </p>
        )}
        {!locationConfirmedNow && (
          <p className="text-sm text-orange-700">
            {mode === "edit" && locationCurrentlyConfirmed
              ? "This listing already has a confirmed location. Confirm the address again only if it changed."
              : "Location not confirmed. You can save a draft, but the location must be confirmed before the listing can be published."}
          </p>
        )}
      </div>

      {/* Delivery */}
      <div>
        <label htmlFor="listing-delivery" className="block text-sm font-medium text-gray-700 mb-1">Delivery Arrangement</label>
        <select id="listing-delivery" value={form.deliveryArrangement}
          onChange={(e) => set("deliveryArrangement", e.target.value as DeliveryArrangement)} className={inputClass}>
          {DELIVERIES.map((d) => <option key={d} value={d}>{DELIVERY_LABELS[d]}</option>)}
        </select>
      </div>
      {form.deliveryArrangement === "PAID_DELIVERY" && (
        <div>
          <label htmlFor="listing-fee" className="block text-sm font-medium text-gray-700 mb-1">Delivery Fee (R) *</label>
          <input id="listing-fee" type="number" min={0} step={0.01} value={form.deliveryFeeRands ?? ""}
            onChange={(e) => set("deliveryFeeRands", Number(e.target.value))} className={inputClass} />
          {errors.deliveryFeeRands && <p className="mt-1 text-sm text-red-600">{errors.deliveryFeeRands}</p>}
        </div>
      )}

      {errorMessage && <p className="text-red-600 text-sm">{errorMessage}</p>}

      <div className="flex gap-3">
        <Button type="submit" disabled={isPending}>
          {isPending ? pendingLabel : submitLabel}
        </Button>
        <Button type="button" variant="outline" onClick={onCancel}>Cancel</Button>
      </div>
    </form>
  );
}
