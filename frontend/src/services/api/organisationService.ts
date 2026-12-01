import { apiRequest } from "./client";
import type {
  AuditLogEntry,
  Organisation,
  OrganisationSummary,
  OrganisationStatus,
  PagedResponse,
  RegisterOrganisationRequest,
  SubmitVerificationRequest,
} from "@/types/organisation";

export const organisationService = {
  register: (data: RegisterOrganisationRequest) =>
    apiRequest<Organisation>("/organisations", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  getMyOrganisation: () => apiRequest<Organisation>("/organisations/me"),

  updateOrganisation: (data: Partial<RegisterOrganisationRequest>) =>
    apiRequest<Organisation>("/organisations/me", {
      method: "PUT",
      body: JSON.stringify(data),
    }),

  submitVerification: (data: SubmitVerificationRequest) =>
    apiRequest<Organisation>("/organisations/me/verification", {
      method: "POST",
      body: JSON.stringify(data),
    }),

  // Admin endpoints
  adminListOrganisations: (status?: OrganisationStatus, page = 0) =>
    apiRequest<PagedResponse<OrganisationSummary>>(
      `/admin/organisations?${status ? `status=${status}&` : ""}page=${page}&size=20`
    ),

  adminGetOrganisation: (id: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}`),

  adminApprove: (id: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}/approve`, { method: "POST" }),

  adminReject: (id: string, reason?: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}/reject`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),

  adminRequestInfo: (id: string, reason?: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}/request-info`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),

  adminSuspend: (id: string, reason?: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}/suspend`, {
      method: "POST",
      body: JSON.stringify({ reason }),
    }),

  adminReactivate: (id: string) =>
    apiRequest<Organisation>(`/admin/organisations/${id}/reactivate`, { method: "POST" }),

  adminGetAuditLog: (id: string) =>
    apiRequest<AuditLogEntry[]>(`/admin/organisations/${id}/audit-log`),
};
