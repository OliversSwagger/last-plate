import type { DeliveryArrangement, FoodCategory } from "./foodListing";

/**
 * One listing in a discovery result. It has no exact address and no coordinates by design.
 * distanceKm is the distance from the search origin rounded to a whole kilometre
 * (0 means under 1 km), or null when the search had no origin.
 */
export interface DiscoveryListing {
  id: string;
  title: string;
  category: FoodCategory;
  quantityRemaining: number;
  unitOfMeasurement: string;
  collectionDeadline: string;
  locationCity: string;
  deliveryArrangement: DeliveryArrangement;
  deliveryFeeRands: number | null;
  distanceKm: number | null;
}

export interface DiscoveryPage {
  content: DiscoveryListing[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface DiscoverySearchParams {
  /** Search origin. Both or neither. */
  lat?: number;
  lon?: number;
  /** Only valid together with an origin. */
  radiusKm?: number;
  category?: FoodCategory;
  delivery?: DeliveryArrangement;
  /** ISO-8601 instant: only listings whose collection deadline is on or before it. */
  collectBefore?: string;
  page?: number;
  size?: number;
}
