import { apiRequest } from "./client";
import type { ConfirmHandoverRequest, Handover } from "@/types/handover";

export const handoverService = {
  getMyHandovers: () => apiRequest<Handover[]>("/handovers/my"),

  getById: (id: string) => apiRequest<Handover>(`/handovers/${id}`),

  acceptFee: (id: string) =>
    apiRequest<Handover>(`/handovers/${id}/accept-fee`, { method: "POST" }),

  confirmByProvider: (id: string, data: ConfirmHandoverRequest) =>
    apiRequest<Handover>(`/handovers/${id}/confirm-provider`, {
      method: "POST",
      body: JSON.stringify(data),
    }),

  confirmByConsumer: (id: string, data: ConfirmHandoverRequest) =>
    apiRequest<Handover>(`/handovers/${id}/confirm-consumer`, {
      method: "POST",
      body: JSON.stringify(data),
    }),
};
