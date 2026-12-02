import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { discoveryService } from "@/services/api/discoveryService";
import { AddressPicker } from "@/components/common/AddressPicker";
import { Button } from "@/components/ui/button";
import {
  CATEGORY_LABELS,
  DELIVERY_LABELS,
  type DeliveryArrangement,
  type FoodCategory,
} from "@/types/foodListing";
import type { DiscoverySearchParams } from "@/types/discovery";

const ALL_CATEGORIES = ["", ...Object.keys(CATEGORY_LABELS)] as (FoodCategory | "")[];
const DELIVERIES = Object.keys(DELIVERY_LABELS) as DeliveryArrangement[];
/** Offered radii in kilometres. The backend enforces its own maximum. */
const RADII_KM = [5, 10, 25, 50, 100];
const DEFAULT_RADIUS_KM = 25;

/** Where the consumer is searching from. Held in the browser only; the backend never stores it. */
interface SearchOrigin {
  lat: number;
  lon: number;
  label: string;
  source: "device" | "address";
}

function distanceText(distanceKm: number): string {
  return distanceKm === 0 ? "Under 1 km away" : `${distanceKm} km away`;
}

export function BrowseFoodPage() {
  const [category, setCategory] = useState<FoodCategory | "">("");
  const [delivery, setDelivery] = useState<DeliveryArrangement | "">("");
  const [collectBefore, setCollectBefore] = useState("");
  const [radiusKm, setRadiusKm] = useState(DEFAULT_RADIUS_KM);
  const [origin, setOrigin] = useState<SearchOrigin | null>(null);
  const [page, setPage] = useState(0);
  const [addressQuery, setAddressQuery] = useState("");
  const [locationMessage, setLocationMessage] = useState<string | null>(null);

  // Only parameters that are set are sent. The search never triggers address lookup.
  const params = useMemo<DiscoverySearchParams>(() => {
    const p: DiscoverySearchParams = { page };
    if (origin) {
      p.lat = origin.lat;
      p.lon = origin.lon;
      p.radiusKm = radiusKm;
    }
    if (category) p.category = category;
    if (delivery) p.delivery = delivery;
    if (collectBefore) p.collectBefore = new Date(collectBefore).toISOString();
    return p;
  }, [origin, radiusKm, category, delivery, collectBefore, page]);

  const { data, isLoading, error } = useQuery({
    queryKey: ["discovery", params],
    queryFn: () => discoveryService.search(params),
  });

  function locateMe() {
    setLocationMessage(null);
    const fallback =
      "We could not get your location. Allow location access in your browser, or type an address instead.";
    if (typeof navigator === "undefined" || !navigator.geolocation) {
      setLocationMessage(fallback);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (position) => {
        setOrigin({
          lat: position.coords.latitude,
          lon: position.coords.longitude,
          label: "My location",
          source: "device",
        });
        setPage(0);
      },
      () => setLocationMessage(fallback)
    );
  }

  function clearOrigin() {
    setOrigin(null);
    setLocationMessage(null);
    setPage(0);
  }

  const confirmedAddressLabel = origin && origin.source === "address" ? origin.label : null;

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Available Food Donations</h1>

      {/* Search location */}
      <section aria-label="Search location" className="mb-6 space-y-3 rounded-lg border bg-white p-4">
        <div className="flex flex-wrap items-center gap-3">
          <Button type="button" size="sm" onClick={locateMe}>Use my location</Button>
          {origin && (
            <>
              <span className="text-sm text-gray-700">Searching near: {origin.label}</span>
              <Button type="button" size="sm" variant="outline" onClick={clearOrigin}>Clear location</Button>
            </>
          )}
        </div>
        {locationMessage && <p role="alert" className="text-sm text-orange-700">{locationMessage}</p>}

        <AddressPicker
          purpose="SEARCH_ORIGIN"
          inputId="search-address"
          inputLabel="Or search near an address"
          placeholder="e.g. 12 Long Street, Cape Town"
          query={addressQuery}
          onQueryChange={setAddressQuery}
          onConfirm={(candidate) => {
            setOrigin({
              lat: candidate.latitude,
              lon: candidate.longitude,
              label: candidate.label,
              source: "address",
            });
            setPage(0);
          }}
          onReset={clearOrigin}
          confirmedLabel={confirmedAddressLabel}
        />

        {origin && (
          <div>
            <label htmlFor="search-radius" className="mr-2 text-sm font-medium text-gray-700">Radius</label>
            <select
              id="search-radius"
              value={radiusKm}
              onChange={(e) => { setRadiusKm(Number(e.target.value)); setPage(0); }}
              className="rounded-md border border-gray-300 px-3 py-1.5 text-sm"
            >
              {RADII_KM.map((km) => <option key={km} value={km}>{km} km</option>)}
            </select>
          </div>
        )}
      </section>

      {/* Filters */}
      <div className="mb-4 flex gap-2 flex-wrap">
        {ALL_CATEGORIES.map((c) => (
          <Button
            key={c}
            size="sm"
            variant={category === c ? "default" : "outline"}
            onClick={() => { setCategory(c); setPage(0); }}
          >
            {c ? CATEGORY_LABELS[c as FoodCategory] : "All"}
          </Button>
        ))}
      </div>
      <div className="mb-6 flex flex-wrap items-end gap-4">
        <div>
          <label htmlFor="filter-delivery" className="block text-sm font-medium text-gray-700 mb-1">Delivery</label>
          <select
            id="filter-delivery"
            value={delivery}
            onChange={(e) => { setDelivery(e.target.value as DeliveryArrangement | ""); setPage(0); }}
            className="rounded-md border border-gray-300 px-3 py-1.5 text-sm"
          >
            <option value="">Any</option>
            {DELIVERIES.map((d) => <option key={d} value={d}>{DELIVERY_LABELS[d]}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="filter-collect-before" className="block text-sm font-medium text-gray-700 mb-1">Collect before</label>
          <input
            id="filter-collect-before"
            type="datetime-local"
            value={collectBefore}
            onChange={(e) => { setCollectBefore(e.target.value); setPage(0); }}
            className="rounded-md border border-gray-300 px-3 py-1.5 text-sm"
          />
        </div>
      </div>

      {isLoading && <p className="text-gray-500">Loading…</p>}
      {error && <p role="alert" className="text-red-600">{(error as Error).message}</p>}

      {data && data.content.length === 0 && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          <p>No food donations match your search.</p>
          {origin && radiusKm < RADII_KM[RADII_KM.length - 1] && (
            <p className="mt-2 text-sm">Try a wider radius.</p>
          )}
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
              {listing.distanceKm !== null && ` · ${distanceText(listing.distanceKm)}`}
            </p>
            <p className="text-sm text-gray-500 mt-1">
              {DELIVERY_LABELS[listing.deliveryArrangement]}
              {listing.deliveryFeeRands ? ` — R${listing.deliveryFeeRands}` : ""}
            </p>
            <p className="text-xs text-gray-400 mt-1">
              Collect by {new Date(listing.collectionDeadline).toLocaleDateString()}
            </p>
            <div className="mt-4 flex-1 flex items-end">
              <Link to={`/donations/${listing.id}`} className="w-full">
                <Button size="sm" className="w-full">View Details</Button>
              </Link>
            </div>
          </div>
        ))}
      </div>

      {data && data.totalPages > 1 && (
        <div className="mt-6 flex items-center justify-center gap-4 text-sm text-gray-600">
          <Button size="sm" variant="outline" disabled={page <= 0} onClick={() => setPage(page - 1)}>Previous</Button>
          <span>Page {data.page + 1} of {data.totalPages}</span>
          <Button size="sm" variant="outline" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>Next</Button>
        </div>
      )}
    </div>
  );
}
