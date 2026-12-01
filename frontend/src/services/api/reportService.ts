import { apiRequest } from "./client";
import type {
  AuditEvent,
  ImpactReport,
  Report,
  ReportStatus,
  SubmitReportRequest,
} from "@/types/report";
import type { PagedResponse } from "@/types/organisation";
import type { Handover } from "@/types/handover";

export const reportService = {
  submit: (data: SubmitReportRequest) =>
    apiRequest<Report>("/reports", { method: "POST", body: JSON.stringify(data) }),

  getMyReports: () => apiRequest<Report[]>("/reports/my"),

  getImpact: () => apiRequest<ImpactReport>("/reports/impact"),

  // Administrator endpoints
  adminList: (status?: ReportStatus, page = 0) =>
    apiRequest<PagedResponse<Report>>(
      `/admin/reports?${status ? `status=${status}&` : ""}page=${page}&size=20`
    ),

  adminReview: (id: string) =>
    apiRequest<Report>(`/admin/reports/${id}/review`, { method: "POST" }),

  adminResolve: (id: string, note?: string) =>
    apiRequest<Report>(`/admin/reports/${id}/resolve`, {
      method: "POST",
      body: JSON.stringify({ note }),
    }),

  adminDismiss: (id: string, note?: string) =>
    apiRequest<Report>(`/admin/reports/${id}/dismiss`, {
      method: "POST",
      body: JSON.stringify({ note }),
    }),

  adminAuditEvents: (page = 0) =>
    apiRequest<PagedResponse<AuditEvent>>(`/admin/audit-events?page=${page}&size=50`),

  adminDiscrepancies: () => apiRequest<Handover[]>("/admin/handovers/discrepancies"),
};
