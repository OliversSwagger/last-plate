import { apiRequest } from "./client";
import type { DiscoveryPage, DiscoverySearchParams } from "@/types/discovery";

/** Builds the query string from the parameters that are actually set. */
export function buildDiscoveryQuery(params: DiscoverySearchParams): string {
  const query = new URLSearchParams();
  const add = (name: string, value: string | number | undefined) => {
    if (value !== undefined && value !== "") {
      query.set(name, String(value));
    }
  };
  add("lat", params.lat);
  add("lon", params.lon);
  add("radiusKm", params.radiusKm);
  add("category", params.category);
  add("delivery", params.delivery);
  add("collectBefore", params.collectBefore);
  add("page", params.page);
  add("size", params.size);
  const text = query.toString();
  return text ? `?${text}` : "";
}

/** Consumer-only food discovery. This replaces the retired general browse endpoint. */
export const discoveryService = {
  search: (params: DiscoverySearchParams = {}) =>
    apiRequest<DiscoveryPage>(`/discovery/food-listings${buildDiscoveryQuery(params)}`),
};
