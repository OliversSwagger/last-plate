/** Why an address is being searched. Mirrors the backend GeocodePurpose. */
export type GeocodePurpose = "LISTING_LOCATION" | "SEARCH_ORIGIN";

export interface AddressSearchRequest {
  query: string;
  purpose: GeocodePurpose;
}

export interface AddressCandidate {
  label: string;
  latitude: number;
  longitude: number;
  matchScore: number | null;
  placeType: string | null;
  locality: string | null;
  postalCode: string | null;
  /** True when the match is weak or is not a specific address. Only drives a warning. */
  lowConfidence: boolean;
}

export interface AddressSearchResponse {
  candidates: AddressCandidate[];
}
