import type { DeliveryArrangement } from "./foodListing";

export type RequestStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED"
  | "CANCELLED"
  | "COMPLETED";

export interface DonationRequest {
  id: string;
  listingId: string;
  listingTitle: string;
  consumerOrganisationId: string;
  requestedQuantity: number;
  approvedQuantity: number | null;
  proposedArrangement: DeliveryArrangement;
  notes: string | null;
  status: RequestStatus;
  rejectionReason: string | null;
  cancellationReason: string | null;
  exactAddress: string | null; // only present when APPROVED
  createdAt: string;
  updatedAt: string;
}

export interface CreateDonationRequestRequest {
  listingId: string;
  requestedQuantity: number;
  proposedArrangement?: DeliveryArrangement;
  notes?: string;
}

export const REQUEST_STATUS_LABELS: Record<RequestStatus, string> = {
  PENDING: "Pending",
  APPROVED: "Approved",
  REJECTED: "Rejected",
  CANCELLED: "Cancelled",
  COMPLETED: "Completed",
};
