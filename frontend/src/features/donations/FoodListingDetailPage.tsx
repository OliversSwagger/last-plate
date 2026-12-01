import { useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { foodListingService } from "@/services/api/foodListingService";
import { donationRequestService } from "@/services/api/donationRequestService";
import { Button } from "@/components/ui/button";
import { CATEGORY_LABELS, DELIVERY_LABELS, STATUS_LABELS } from "@/types/foodListing";

export function FoodListingDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [qty, setQty] = useState(1);
  const [notes, setNotes] = useState("");
  const [requestError, setRequestError] = useState<string | null>(null);
  const [requested, setRequested] = useState(false);

  const { data: listing, isLoading, error } = useQuery({
    queryKey: ["food-listing", id],
    queryFn: () => foodListingService.getById(id!),
    enabled: !!id,
  });

  const requestMutation = useMutation({
    mutationFn: () =>
      donationRequestService.submit({
        listingId: id!,
        requestedQuantity: qty,
        notes: notes || undefined,
        proposedArrangement: listing?.deliveryArrangement,
      }),
    onSuccess: () => {
      setRequested(true);
      queryClient.invalidateQueries({ queryKey: ["food-listing", id] });
      queryClient.invalidateQueries({ queryKey: ["my-donation-requests"] });
    },
    onError: (err: Error) => setRequestError(err.message),
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;
  if (!listing) return null;

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="flex items-center gap-4">
        <button onClick={() => navigate(-1)} className="text-blue-600 hover:underline text-sm">← Back</button>
        <h1 className="text-2xl font-bold text-gray-900">{listing.title}</h1>
        <span className="rounded-full bg-gray-100 px-3 py-1 text-sm font-medium text-gray-700">
          {STATUS_LABELS[listing.status]}
        </span>
      </div>

      <div className="rounded-lg border bg-white p-6 shadow-sm space-y-4">
        <div className="grid grid-cols-2 gap-4 text-sm">
          <div><dt className="font-medium text-gray-700">Category</dt><dd>{CATEGORY_LABELS[listing.category]}</dd></div>
          <div><dt className="font-medium text-gray-700">Available</dt><dd className="font-semibold text-green-700">{listing.quantityRemaining} {listing.unitOfMeasurement}</dd></div>
          <div><dt className="font-medium text-gray-700">Location</dt><dd>{listing.locationCity}, {listing.locationCountry}</dd></div>
          <div><dt className="font-medium text-gray-700">Deadline</dt><dd>{new Date(listing.collectionDeadline).toLocaleString()}</dd></div>
          {listing.useByDate && <div><dt className="font-medium text-gray-700">Use By</dt><dd>{listing.useByDate}</dd></div>}
          {listing.storageRequirements && <div><dt className="font-medium text-gray-700">Storage</dt><dd>{listing.storageRequirements}</dd></div>}
          {listing.allergens && <div><dt className="font-medium text-gray-700">Allergens</dt><dd className="text-orange-700">{listing.allergens}</dd></div>}
          <div><dt className="font-medium text-gray-700">Delivery</dt><dd>{DELIVERY_LABELS[listing.deliveryArrangement]}{listing.deliveryFeeRands ? ` — R${listing.deliveryFeeRands}` : ""}</dd></div>
        </div>
        {listing.description && <p className="text-gray-700 text-sm mt-2">{listing.description}</p>}
      </div>

      {/* Request form */}
      {listing.requestable && !requested && (
        <div className="rounded-lg border bg-white p-6 shadow-sm space-y-4">
          <h2 className="font-semibold text-gray-900">Request This Donation</h2>
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">
                Quantity ({listing.unitOfMeasurement}) *
              </label>
              <input
                type="number"
                min={1}
                max={listing.quantityRemaining}
                value={qty}
                onChange={(e) => setQty(Number(e.target.value))}
                className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Notes (optional)</label>
            <textarea
              rows={2}
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
              placeholder="Any special requirements or notes for the provider…"
            />
          </div>
          {listing.deliveryArrangement === "PAID_DELIVERY" && listing.deliveryFeeRands != null && (
            <div className="rounded bg-yellow-50 border border-yellow-200 p-3 text-sm text-yellow-800">
              <strong>Delivery fee: R{listing.deliveryFeeRands}</strong> — by submitting this request you acknowledge the delivery fee. Payment is arranged directly with the provider outside the platform.
            </div>
          )}
          {requestError && <p className="text-red-600 text-sm">{requestError}</p>}
          <Button
            onClick={() => requestMutation.mutate()}
            disabled={requestMutation.isPending || qty < 1 || qty > listing.quantityRemaining}
          >
            {requestMutation.isPending ? "Submitting…" : "Submit Request"}
          </Button>
        </div>
      )}

      {requested && (
        <div className="rounded-lg border border-green-200 bg-green-50 p-4">
          <p className="text-green-800 font-semibold">Request submitted!</p>
          <p className="text-green-700 text-sm mt-1">The provider will review your request. Check your requests for updates.</p>
          <button
            onClick={() => navigate("/requests/my")}
            className="mt-3 text-sm text-green-700 underline"
          >
            View my requests →
          </button>
        </div>
      )}

      {!listing.requestable && listing.status === "AVAILABLE" && (
        <div className="rounded-lg border border-gray-200 bg-gray-50 p-4">
          <p className="text-gray-600 text-sm">This listing is fully reserved.</p>
        </div>
      )}
    </div>
  );
}
