export type ReportTargetType = "LISTING" | "REQUEST" | "HANDOVER" | "ORGANISATION" | "OTHER";

export type ReportStatus = "OPEN" | "UNDER_REVIEW" | "RESOLVED" | "DISMISSED";

export interface Report {
  id: string;
  reporterOrganisationId: string;
  targetType: ReportTargetType;
  targetId: string | null;
  subject: string;
  description: string;
  status: ReportStatus;
  resolutionNote: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SubmitReportRequest {
  targetType: ReportTargetType;
  targetId?: string;
  subject: string;
  description: string;
}

export interface AuditEvent {
  id: string;
  actorUserId: string | null;
  action: string;
  targetType: string;
  targetId: string | null;
  detail: string | null;
  createdAt: string;
}

export interface ImpactReport {
  totalListings: number;
  totalRequests: number;
  approvedRequests: number;
  completedHandovers: number;
  handoversWithDiscrepancy: number;
  approvedServiceProviders: number;
  approvedServiceConsumers: number;
  quantityReceivedByUnit: Array<{ unit: string; quantity: number }>;
  generatedAt: string;
}

export const TARGET_TYPE_LABELS: Record<ReportTargetType, string> = {
  LISTING: "A food listing",
  REQUEST: "A donation request",
  HANDOVER: "A handover",
  ORGANISATION: "An organisation",
  OTHER: "Something else",
};

export const REPORT_STATUS_LABELS: Record<ReportStatus, string> = {
  OPEN: "Open",
  UNDER_REVIEW: "Under review",
  RESOLVED: "Resolved",
  DISMISSED: "Dismissed",
};
