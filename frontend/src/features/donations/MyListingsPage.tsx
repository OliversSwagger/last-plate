import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { foodListingService } from "@/services/api/foodListingService";
import { Button } from "@/components/ui/button";
import {
  CATEGORY_LABELS,
  DELIVERY_LABELS,
  STATUS_LABELS,
  type FoodListing,
  type ListingStatus,
} from "@/types/foodListing";

/** A DRAFT or AVAILABLE listing whose collection location has not been confirmed yet. */
function needsLocation(listing: FoodListing): boolean {
  return (listing.status === "DRAFT" || listing.status === "AVAILABLE") && !listing.locationConfirmed;
}

function statusClass(status: ListingStatus): string {
  const map: Record<ListingStatus, string> = {
    DRAFT: "bg-gray-100 text-gray-700",
    AVAILABLE: "bg-green-100 text-green-800",
    WITHDRAWN: "bg-yellow-100 text-yellow-800",
    EXPIRED: "bg-red-100 text-red-700",
    FULLY_RESERVED: "bg-blue-100 text-blue-800",
  };
  return map[status];
}

export function MyListingsPage() {
  const queryClient = useQueryClient();

  const { data: listings, isLoading, error } = useQuery({
    queryKey: ["my-food-listings"],
    queryFn: foodListingService.getMyListings,
  });

  const publishMutation = useMutation({
    mutationFn: foodListingService.publish,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["my-food-listings"] }),
  });

  const withdrawMutation = useMutation({
    mutationFn: foodListingService.withdraw,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["my-food-listings"] }),
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  const actionError = publishMutation.isError
    ? (publishMutation.error as Error).message
    : withdrawMutation.isError
      ? (withdrawMutation.error as Error).message
      : null;

  return (
    <div>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">My Food Listings</h1>
        <Link to="/donations/new">
          <Button>+ New Listing</Button>
        </Link>
      </div>

      {actionError && (
        <p role="alert" className="mb-4 text-sm text-red-600">{actionError}</p>
      )}

      {!listings?.length && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          <p className="mb-4">No listings yet.</p>
          <Link to="/donations/new"><Button>Create your first listing</Button></Link>
        </div>
      )}

      <div className="space-y-4">
        {listings?.map((listing) => (
          <div key={listing.id} className="rounded-lg border bg-white p-5 shadow-sm">
            <div className="flex items-start justify-between">
              <div>
                <h2 className="font-semibold text-gray-900">{listing.title}</h2>
                <p className="text-sm text-gray-500 mt-0.5">
                  {CATEGORY_LABELS[listing.category]} · {listing.locationCity}
                </p>
              </div>
              <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${statusClass(listing.status)}`}>
                {STATUS_LABELS[listing.status]}
              </span>
            </div>

            <div className="mt-3 grid grid-cols-3 gap-3 text-sm">
              <div><span className="font-medium text-gray-700">Available:</span> {listing.quantityAvailable} {listing.unitOfMeasurement}</div>
              <div><span className="font-medium text-gray-700">Reserved:</span> {listing.quantityReserved} {listing.unitOfMeasurement}</div>
              <div><span className="font-medium text-gray-700">Deadline:</span> {new Date(listing.collectionDeadline).toLocaleDateString()}</div>
            </div>

            <p className="mt-2 text-sm text-gray-500">{DELIVERY_LABELS[listing.deliveryArrangement]}{listing.deliveryFeeRands ? ` — R${listing.deliveryFeeRands}` : ""}</p>

            {needsLocation(listing) && (
              <p className="mt-2 inline-block rounded-full bg-orange-100 px-2.5 py-0.5 text-xs font-medium text-orange-800">
                Location not confirmed
              </p>
            )}

            <div className="mt-4 flex flex-wrap gap-2">
              {listing.status === "DRAFT" && (
                <Button size="sm" onClick={() => publishMutation.mutate(listing.id)}
                  disabled={publishMutation.isPending || !listing.locationConfirmed}>Publish</Button>
              )}
              {listing.status === "AVAILABLE" && (
                <Button size="sm" variant="outline" onClick={() => withdrawMutation.mutate(listing.id)}
                  disabled={withdrawMutation.isPending}>Withdraw</Button>
              )}
              {(listing.status === "DRAFT" || listing.status === "AVAILABLE") && (
                <Link to={`/donations/${listing.id}/edit`}>
                  <Button size="sm" variant="outline">
                    {needsLocation(listing) ? "Confirm location" : "Edit"}
                  </Button>
                </Link>
              )}
              <Link to={`/requests/incoming/${listing.id}`}>
                <Button size="sm" variant="outline">Requests</Button>
              </Link>
              <Link to={`/donations/${listing.id}`}>
                <Button size="sm" variant="outline">View</Button>
              </Link>
            </div>
            {listing.status === "DRAFT" && !listing.locationConfirmed && (
              <p className="mt-2 text-xs text-gray-600">
                Confirm the collection location before publishing this listing.
              </p>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
