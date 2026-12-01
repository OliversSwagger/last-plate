export type PlatformRole = "SERVICE_PROVIDER" | "SERVICE_CONSUMER";

export type OrganisationStatus =
  | "PENDING_VERIFICATION"
  | "PENDING_REVIEW"
  | "APPROVED"
  | "MORE_INFO_REQUIRED"
  | "REJECTED"
  | "SUSPENDED";

export interface OrganisationVerificationSummary {
  organisationCategory: string | null;
  registrationNumber: string | null;
  primaryContactName: string;
  activitiesDescription: string;
  submittedAt: string;
}

export interface Organisation {
  id: string;
  name: string;
  description: string | null;
  platformRole: PlatformRole;
  status: OrganisationStatus;
  contactEmail: string;
  contactPhone: string | null;
  addressLine1: string | null;
  addressLine2: string | null;
  city: string;
  country: string;
  createdAt: string;
  verification: OrganisationVerificationSummary | null;
}

export interface OrganisationSummary {
  id: string;
  name: string;
  platformRole: PlatformRole;
  status: OrganisationStatus;
  city: string;
  country: string;
  createdAt: string;
}

export interface RegisterOrganisationRequest {
  name: string;
  description?: string;
  platformRole: PlatformRole;
  contactEmail: string;
  contactPhone?: string;
  addressLine1?: string;
  addressLine2?: string;
  city: string;
  country: string;
}

export interface SubmitVerificationRequest {
  organisationCategory?: string;
  registrationNumber?: string;
  primaryContactName: string;
  activitiesDescription: string;
}

export interface AuditLogEntry {
  id: string;
  action: string;
  reason: string | null;
  createdAt: string;
}

export interface PagedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export const STATUS_LABELS: Record<OrganisationStatus, string> = {
  PENDING_VERIFICATION: "Pending Verification",
  PENDING_REVIEW: "Under Review",
  APPROVED: "Approved",
  MORE_INFO_REQUIRED: "More Information Required",
  REJECTED: "Rejected",
  SUSPENDED: "Suspended",
};

export const ROLE_LABELS: Record<PlatformRole, string> = {
  SERVICE_PROVIDER: "Service Provider",
  SERVICE_CONSUMER: "Service Consumer",
};
