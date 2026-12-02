import { apiRequest } from "./client";
import type { AddressSearchResponse, GeocodePurpose } from "@/types/geocoding";

/**
 * Address search. The backend calls the geocoding provider; the browser never talks to AWS and
 * never holds provider credentials. Call this only from an explicit user action ("Find address"),
 * never while typing and never as part of a search.
 */
export const geocodingService = {
  search: (query: string, purpose: GeocodePurpose) =>
    apiRequest<AddressSearchResponse>("/geocoding/addresses/search", {
      method: "POST",
      body: JSON.stringify({ query, purpose }),
    }),
};
