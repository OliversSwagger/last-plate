export type FoodCategory =
  | "PREPARED_MEALS"
  | "FRESH_PRODUCE"
  | "BAKERY"
  | "DAIRY"
  | "MEAT_AND_FISH"
  | "DRY_GOODS"
  | "BEVERAGES"
  | "OTHER";

export type ListingStatus =
  | "DRAFT"
  | "AVAILABLE"
  | "WITHDRAWN"
  | "EXPIRED"
  | "FULLY_RESERVED";

export type DeliveryArrangement =
  | "COLLECTION"
  | "FREE_DELIVERY"
  | "PAID_DELIVERY";

export interface FoodListing {
  id: string;
  organisationId: string;
  title: string;
  description: string | null;
  category: FoodCategory;
  quantityAvailable: number;
  quantityReserved: number;
  quantityRemaining: number;
  unitOfMeasurement: string;
  preparationDate: string | null;
  useByDate: string | null;
  storageRequirements: string | null;
  allergens: string | null;
  collectionDeadline: string;
  locationCity: string;
  locationCountry: string;
  deliveryArrangement: DeliveryArrangement;
  deliveryFeeRands: number | null;
  status: ListingStatus;
  requestable: boolean;
  createdAt: string;
  updatedAt: string;
  /**
   * Whether a collection location has been confirmed. Present only on the owning provider's
   * responses (null on public views). The backend never returns the coordinates themselves.
   */
  locationConfirmed?: boolean | null;
}

export interface CreateFoodListingRequest {
  title: string;
  description?: string;
  category: FoodCategory;
  quantityAvailable: number;
  unitOfMeasurement: string;
  preparationDate?: string;
  useByDate?: string;
  storageRequirements?: string;
  allergens?: string;
  collectionDeadline: string;
  locationCity: string;
  locationCountry?: string;
  exactAddress?: string;
  deliveryArrangement?: DeliveryArrangement;
  deliveryFeeRands?: number;
  /** Confirmed collection position. Sent together, and only after the provider picked a geocoded candidate. */
  latitude?: number;
  longitude?: number;
}

export const CATEGORY_LABELS: Record<FoodCategory, string> = {
  PREPARED_MEALS: "Prepared Meals",
  FRESH_PRODUCE: "Fresh Produce",
  BAKERY: "Bakery",
  DAIRY: "Dairy",
  MEAT_AND_FISH: "Meat & Fish",
  DRY_GOODS: "Dry Goods",
  BEVERAGES: "Beverages",
  OTHER: "Other",
};

export const STATUS_LABELS: Record<ListingStatus, string> = {
  DRAFT: "Draft",
  AVAILABLE: "Available",
  WITHDRAWN: "Withdrawn",
  EXPIRED: "Expired",
  FULLY_RESERVED: "Fully Reserved",
};

export const DELIVERY_LABELS: Record<DeliveryArrangement, string> = {
  COLLECTION: "Collection by recipient",
  FREE_DELIVERY: "Free delivery by provider",
  PAID_DELIVERY: "Paid delivery",
};
