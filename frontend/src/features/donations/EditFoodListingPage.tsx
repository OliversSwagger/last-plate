import { useNavigate, useParams } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { foodListingService } from "@/services/api/foodListingService";
import type { CreateFoodListingRequest, FoodListing } from "@/types/foodListing";
import { ListingForm } from "./ListingForm";

/** ISO instant to the "YYYY-MM-DDTHH:mm" local value a datetime-local input expects. */
function toDatetimeLocal(iso: string): string {
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function toInitialValues(listing: FoodListing): Partial<CreateFoodListingRequest> {
  return {
    title: listing.title,
    description: listing.description ?? undefined,
    category: listing.category,
    quantityAvailable: listing.quantityAvailable,
    unitOfMeasurement: listing.unitOfMeasurement,
    preparationDate: listing.preparationDate ?? undefined,
    useByDate: listing.useByDate ?? undefined,
    storageRequirements: listing.storageRequirements ?? undefined,
    allergens: listing.allergens ?? undefined,
    collectionDeadline: toDatetimeLocal(listing.collectionDeadline),
    locationCity: listing.locationCity,
    locationCountry: listing.locationCountry,
    deliveryArrangement: listing.deliveryArrangement,
    deliveryFeeRands: listing.deliveryFeeRands ?? undefined,
    // The exact address is never returned by the backend, so it starts empty and must be typed again
    exactAddress: "",
  };
}

/**
 * Edit a DRAFT or AVAILABLE listing. This is where a provider confirms the location of a listing
 * created before location confirmation existed. Existing listings are never changed automatically.
 */
export function EditFoodListingPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  // The provider's own listings carry locationConfirmed; the public detail response does not
  const { data: listings, isLoading, error } = useQuery({
    queryKey: ["my-food-listings"],
    queryFn: foodListingService.getMyListings,
  });

  const mutation = useMutation({
    mutationFn: (payload: CreateFoodListingRequest) => foodListingService.update(id!, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["my-food-listings"] });
      navigate("/donations/my-listings");
    },
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  const listing = listings?.find((l) => l.id === id);
  if (!listing) {
    return <p className="text-gray-600">This listing was not found among your listings.</p>;
  }

  return (
    <div className="max-w-2xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Edit Food Listing</h1>
      <ListingForm
        mode="edit"
        initialValues={toInitialValues(listing)}
        locationCurrentlyConfirmed={listing.locationConfirmed === true}
        submitLabel="Save Changes"
        pendingLabel="Saving…"
        isPending={mutation.isPending}
        errorMessage={mutation.isError ? (mutation.error as Error).message : null}
        onSubmit={(payload) => mutation.mutate(payload)}
        onCancel={() => navigate(-1)}
      />
    </div>
  );
}
