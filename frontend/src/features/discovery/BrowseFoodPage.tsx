import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { foodListingService } from "@/services/api/foodListingService";
import { Button } from "@/components/ui/button";
import {
  CATEGORY_LABELS,
  DELIVERY_LABELS,
  type FoodCategory,
} from "@/types/foodListing";

const ALL_CATEGORIES = ["", ...Object.keys(CATEGORY_LABELS)] as (FoodCategory | "")[];

export function BrowseFoodPage() {
  const [category, setCategory] = useState<FoodCategory | "">("");

  const { data, isLoading, error } = useQuery({
    queryKey: ["available-food", category],
    queryFn: () => foodListingService.getAvailable(category || undefined),
  });

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Available Food Donations</h1>

      {/* Category filter */}
      <div className="flex gap-2 flex-wrap mb-6">
        {ALL_CATEGORIES.map((c) => (
          <Button
            key={c}
            size="sm"
            variant={category === c ? "default" : "outline"}
            onClick={() => setCategory(c)}
          >
            {c ? CATEGORY_LABELS[c as FoodCategory] : "All"}
          </Button>
        ))}
      </div>

      {isLoading && <p className="text-gray-500">Loading…</p>}
      {error && <p className="text-red-600">{(error as Error).message}</p>}

      {data && data.content.length === 0 && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          No food donations available right now.
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {data?.content.map((listing) => (
          <div key={listing.id} className="rounded-lg border bg-white p-5 shadow-sm flex flex-col">
            <div className="flex items-start justify-between mb-2">
              <h2 className="font-semibold text-gray-900">{listing.title}</h2>
              <span className="ml-2 rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-800 shrink-0">
                {listing.quantityRemaining} {listing.unitOfMeasurement}
              </span>
            </div>
            <p className="text-sm text-gray-500">
              {CATEGORY_LABELS[listing.category]} · {listing.locationCity}
            </p>
            <p className="text-sm text-gray-500 mt-1">
              {DELIVERY_LABELS[listing.deliveryArrangement]}
              {listing.deliveryFeeRands ? ` — R${listing.deliveryFeeRands}` : ""}
            </p>
            <p className="text-xs text-gray-400 mt-1">
              Collect by {new Date(listing.collectionDeadline).toLocaleDateString()}
            </p>
            {listing.useByDate && (
              <p className="text-xs text-orange-600 mt-0.5">Use by {listing.useByDate}</p>
            )}
            <div className="mt-4 flex-1 flex items-end">
              <Link to={`/donations/${listing.id}`} className="w-full">
                <Button size="sm" className="w-full">View Details</Button>
              </Link>
            </div>
          </div>
        ))}
      </div>

      {data && data.totalPages > 1 && (
        <p className="mt-4 text-sm text-gray-500 text-center">
          Showing page 1 of {data.totalPages}
        </p>
      )}
    </div>
  );
}
