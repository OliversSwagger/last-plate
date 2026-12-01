import type { DeliveryArrangement } from "./foodListing";

export type HandoverStatus =
  | "PENDING_FEE_ACCEPTANCE"
  | "PENDING_PROVIDER_CONFIRMATION"
  | "PENDING_CONSUMER_CONFIRMATION"
  | "COMPLETED"
  | "DISCREPANCY";

export interface Handover {
  id: string;
  donationRequestId: string;
  listingId: string;
  providerOrganisationId: string;
  consumerOrganisationId: string;
  agreedArrangement: DeliveryArrangement;
  agreedDeliveryFeeRands: number | null;
  feeAcceptedAt: string | null;
  actualQuantityHandedOver: number | null;
  providerConfirmedAt: string | null;
  providerNotes: string | null;
  actualQuantityReceived: number | null;
  consumerConfirmedAt: string | null;
  consumerNotes: string | null;
  status: HandoverStatus;
  discrepancyNote: string | null;
  completedAt: string | null;
  createdAt: string;
}

export interface ConfirmHandoverRequest {
  actualQuantity: number;
  notes?: string;
}

export const HANDOVER_STATUS_LABELS: Record<HandoverStatus, string> = {
  PENDING_FEE_ACCEPTANCE: "Awaiting delivery fee acceptance",
  PENDING_PROVIDER_CONFIRMATION: "Awaiting provider confirmation",
  PENDING_CONSUMER_CONFIRMATION: "Awaiting consumer confirmation",
  COMPLETED: "Completed",
  DISCREPANCY: "Completed with quantity discrepancy",
};
