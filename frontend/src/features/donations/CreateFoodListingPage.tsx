import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { foodListingService } from "@/services/api/foodListingService";
import { Button } from "@/components/ui/button";
import {
  CATEGORY_LABELS,
  DELIVERY_LABELS,
  type CreateFoodListingRequest,
  type DeliveryArrangement,
  type FoodCategory,
} from "@/types/foodListing";

const CATEGORIES = Object.keys(CATEGORY_LABELS) as FoodCategory[];
const DELIVERIES = Object.keys(DELIVERY_LABELS) as DeliveryArrangement[];

export function CreateFoodListingPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState<CreateFoodListingRequest>({
    title: "",
    category: "PREPARED_MEALS",
    quantityAvailable: 1,
    unitOfMeasurement: "kg",
    collectionDeadline: "",
    locationCity: "",
    deliveryArrangement: "COLLECTION",
  });
  const [errors, setErrors] = useState<Record<string, string>>({});

  const mutation = useMutation({
    mutationFn: foodListingService.create,
    onSuccess: () => navigate("/donations/my-listings"),
  });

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
    setErrors(e);
    return Object.keys(e).length === 0;
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!validate()) return;
    // Convert local datetime string to ISO instant
    const payload = {
      ...form,
      collectionDeadline: form.collectionDeadline
        ? new Date(form.collectionDeadline).toISOString()
        : "",
    };
    mutation.mutate(payload);
  }

  const set = (field: keyof CreateFoodListingRequest, value: unknown) =>
    setForm((f) => ({ ...f, [field]: value }));

  return (
    <div className="max-w-2xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Create Food Listing</h1>
      <form onSubmit={handleSubmit} className="space-y-5">

        {/* Title */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Title *</label>
          <input type="text" value={form.title} onChange={(e) => set("title", e.target.value)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="e.g. Surplus Bread Loaves" />
          {errors.title && <p className="mt-1 text-sm text-red-600">{errors.title}</p>}
        </div>

        {/* Category */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Food Category *</label>
          <select value={form.category} onChange={(e) => set("category", e.target.value as FoodCategory)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm">
            {CATEGORIES.map((c) => <option key={c} value={c}>{CATEGORY_LABELS[c]}</option>)}
          </select>
        </div>

        {/* Quantity + Unit */}
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Quantity Available *</label>
            <input type="number" min={1} value={form.quantityAvailable}
              onChange={(e) => set("quantityAvailable", Number(e.target.value))}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
            {errors.quantityAvailable && <p className="mt-1 text-sm text-red-600">{errors.quantityAvailable}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Unit *</label>
            <input type="text" value={form.unitOfMeasurement}
              onChange={(e) => set("unitOfMeasurement", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="kg, loaves, portions…" />
            {errors.unitOfMeasurement && <p className="mt-1 text-sm text-red-600">{errors.unitOfMeasurement}</p>}
          </div>
        </div>

        {/* Description */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
          <textarea rows={3} value={form.description ?? ""} onChange={(e) => set("description", e.target.value)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
        </div>

        {/* Dates */}
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Use-By Date</label>
            <input type="date" value={form.useByDate ?? ""} onChange={(e) => set("useByDate", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Collection Deadline *</label>
            <input type="datetime-local" value={form.collectionDeadline}
              onChange={(e) => set("collectionDeadline", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
            {errors.collectionDeadline && <p className="mt-1 text-sm text-red-600">{errors.collectionDeadline}</p>}
          </div>
        </div>

        {/* Storage + Allergens */}
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Storage Requirements</label>
            <input type="text" value={form.storageRequirements ?? ""} onChange={(e) => set("storageRequirements", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="e.g. Keep refrigerated" />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Allergens</label>
            <input type="text" value={form.allergens ?? ""} onChange={(e) => set("allergens", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="e.g. Gluten, Dairy" />
          </div>
        </div>

        {/* Location */}
        <div className="grid grid-cols-2 gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">City *</label>
            <input type="text" value={form.locationCity} onChange={(e) => set("locationCity", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
            {errors.locationCity && <p className="mt-1 text-sm text-red-600">{errors.locationCity}</p>}
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Exact Collection Address</label>
            <input type="text" value={form.exactAddress ?? ""} onChange={(e) => set("exactAddress", e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="Only shared after request approval" />
          </div>
        </div>

        {/* Delivery */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Delivery Arrangement</label>
          <select value={form.deliveryArrangement} onChange={(e) => set("deliveryArrangement", e.target.value as DeliveryArrangement)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm">
            {DELIVERIES.map((d) => <option key={d} value={d}>{DELIVERY_LABELS[d]}</option>)}
          </select>
        </div>
        {form.deliveryArrangement === "PAID_DELIVERY" && (
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Delivery Fee (R) *</label>
            <input type="number" min={0} step={0.01} value={form.deliveryFeeRands ?? ""}
              onChange={(e) => set("deliveryFeeRands", Number(e.target.value))}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
            {errors.deliveryFeeRands && <p className="mt-1 text-sm text-red-600">{errors.deliveryFeeRands}</p>}
          </div>
        )}

        {mutation.isError && <p className="text-red-600 text-sm">{(mutation.error as Error).message}</p>}

        <div className="flex gap-3">
          <Button type="submit" disabled={mutation.isPending}>
            {mutation.isPending ? "Saving…" : "Save as Draft"}
          </Button>
          <Button type="button" variant="outline" onClick={() => navigate(-1)}>Cancel</Button>
        </div>
      </form>
    </div>
  );
}
