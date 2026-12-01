import { apiRequest } from "./client";
import type { CreateDonationRequestRequest, DonationRequest } from "@/types/donationRequest";

export const donationRequestService = {
  submit: (data: CreateDonationRequestRequest) =>
    apiRequest<DonationRequest>("/donation-requests", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  getMyRequests: () => apiRequest<DonationRequest[]>("/donation-requests/my"),

  getForListing: (listingId: string) =>
    apiRequest<DonationRequest[]>(`/donation-requests/for-listing/${listingId}`),

  getById: (id: string) => apiRequest<DonationRequest>(`/donation-requests/${id}`),

  approve: (id: string) =>
    apiRequest<DonationRequest>(`/donation-requests/${id}/approve`, { method: "POST" }),

  reject: (id: string, reason?: string) =>
    apiRequest<DonationRequest>(`/donation-requests/${id}/reject`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),

  cancel: (id: string, reason?: string) =>
    apiRequest<DonationRequest>(`/donation-requests/${id}/cancel`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),
};
