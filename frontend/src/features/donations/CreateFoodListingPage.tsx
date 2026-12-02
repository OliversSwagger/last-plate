import { useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { foodListingService } from "@/services/api/foodListingService";
import { ListingForm } from "./ListingForm";

export function CreateFoodListingPage() {
  const navigate = useNavigate();

  const mutation = useMutation({
    mutationFn: foodListingService.create,
    onSuccess: () => navigate("/donations/my-listings"),
  });

  return (
    <div className="max-w-2xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Create Food Listing</h1>
      <ListingForm
        mode="create"
        submitLabel="Save as Draft"
        pendingLabel="Saving…"
        isPending={mutation.isPending}
        errorMessage={mutation.isError ? (mutation.error as Error).message : null}
        onSubmit={(payload) => mutation.mutate(payload)}
        onCancel={() => navigate(-1)}
      />
    </div>
  );
}
