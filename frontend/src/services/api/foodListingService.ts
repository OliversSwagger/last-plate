import { apiRequest } from "./client";
import type { CreateFoodListingRequest, FoodListing } from "@/types/foodListing";

export const foodListingService = {
  create: (data: CreateFoodListingRequest) =>
    apiRequest<FoodListing>("/food-listings", { method: "POST", body: JSON.stringify(data) }),

  getMyListings: () => apiRequest<FoodListing[]>("/food-listings/my"),

  getById: (id: string) => apiRequest<FoodListing>(`/food-listings/${id}`),

  update: (id: string, data: CreateFoodListingRequest) =>
    apiRequest<FoodListing>(`/food-listings/${id}`, { method: "PUT", body: JSON.stringify(data) }),

  publish: (id: string) =>
    apiRequest<FoodListing>(`/food-listings/${id}/publish`, { method: "POST" }),

  withdraw: (id: string) =>
    apiRequest<FoodListing>(`/food-listings/${id}/withdraw`, { method: "POST" }),
};
