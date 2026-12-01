import { useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { organisationService } from "@/services/api/organisationService";
import { Button } from "@/components/ui/button";
import { STATUS_LABELS, ROLE_LABELS } from "@/types/organisation";

export function AdminOrganisationDetailPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [reason, setReason] = useState("");
  const [actionError, setActionError] = useState<string | null>(null);

  const { data: org, isLoading } = useQuery({
    queryKey: ["admin-organisation", id],
    queryFn: () => organisationService.adminGetOrganisation(id!),
    enabled: !!id,
  });

  const { data: auditLog } = useQuery({
    queryKey: ["admin-organisation-audit", id],
    queryFn: () => organisationService.adminGetAuditLog(id!),
    enabled: !!id,
  });

  function makeAction(fn: () => Promise<unknown>, label: string) {
    return useMutation({
      mutationFn: fn,
      onSuccess: () => {
        queryClient.invalidateQueries({ queryKey: ["admin-organisation", id] });
        queryClient.invalidateQueries({ queryKey: ["admin-organisation-audit", id] });
        queryClient.invalidateQueries({ queryKey: ["admin-organisations"] });
        setReason("");
        setActionError(null);
      },
      onError: (err: Error) => setActionError(err.message),
    });
  }

  const approveMutation = makeAction(() => organisationService.adminApprove(id!), "Approve");
  const rejectMutation = makeAction(() => organisationService.adminReject(id!, reason), "Reject");
  const requestInfoMutation = makeAction(() => organisationService.adminRequestInfo(id!, reason), "Request Info");
  const suspendMutation = makeAction(() => organisationService.adminSuspend(id!, reason), "Suspend");
  const reactivateMutation = makeAction(() => organisationService.adminReactivate(id!), "Reactivate");

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (!org) return <p className="text-red-600">Organisation not found.</p>;

  const isPending = org.status === "PENDING_REVIEW";
  const isApproved = org.status === "APPROVED";
  const isSuspended = org.status === "SUSPENDED";

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="flex items-center gap-4">
        <button onClick={() => navigate(-1)} className="text-blue-600 hover:underline text-sm">← Back</button>
        <h1 className="text-2xl font-bold text-gray-900">{org.name}</h1>
        <span className="rounded-full bg-gray-100 px-3 py-1 text-sm font-medium text-gray-700">
          {STATUS_LABELS[org.status]}
        </span>
      </div>

      <div className="rounded-lg border bg-white p-6 shadow-sm space-y-3 text-sm">
        <div className="grid grid-cols-2 gap-3">
          <div><span className="font-medium text-gray-700">Role:</span> <span>{ROLE_LABELS[org.platformRole]}</span></div>
          <div><span className="font-medium text-gray-700">Email:</span> <span>{org.contactEmail}</span></div>
          {org.contactPhone && <div><span className="font-medium text-gray-700">Phone:</span> <span>{org.contactPhone}</span></div>}
          <div><span className="font-medium text-gray-700">City:</span> <span>{org.city}, {org.country}</span></div>
        </div>
        {org.description && <p className="text-gray-600">{org.description}</p>}
      </div>

      {org.verification && (
        <div className="rounded-lg border bg-white p-6 shadow-sm">
          <h2 className="font-semibold text-gray-900 mb-3">Verification Information</h2>
          <dl className="space-y-2 text-sm">
            <div><dt className="font-medium text-gray-700">Contact:</dt><dd>{org.verification.primaryContactName}</dd></div>
            {org.verification.organisationCategory && <div><dt className="font-medium text-gray-700">Category:</dt><dd>{org.verification.organisationCategory}</dd></div>}
            {org.verification.registrationNumber && <div><dt className="font-medium text-gray-700">Reg #:</dt><dd>{org.verification.registrationNumber}</dd></div>}
            <div><dt className="font-medium text-gray-700">Activities:</dt><dd className="whitespace-pre-wrap">{org.verification.activitiesDescription}</dd></div>
          </dl>
        </div>
      )}

      {/* Admin Actions */}
      <div className="rounded-lg border bg-white p-6 shadow-sm space-y-4">
        <h2 className="font-semibold text-gray-900">Actions</h2>
        {(isPending || isApproved || isSuspended) && (
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Reason / Note (optional)</label>
            <textarea rows={2} value={reason} onChange={(e) => setReason(e.target.value)} className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="Add a reason or note for this decision…" />
          </div>
        )}
        {actionError && <p className="text-red-600 text-sm">{actionError}</p>}
        <div className="flex flex-wrap gap-2">
          {isPending && (
            <>
              <Button onClick={() => approveMutation.mutate()} disabled={approveMutation.isPending} className="bg-green-600 hover:bg-green-700">Approve</Button>
              <Button onClick={() => rejectMutation.mutate()} disabled={rejectMutation.isPending} variant="destructive">Reject</Button>
              <Button onClick={() => requestInfoMutation.mutate()} disabled={requestInfoMutation.isPending} variant="outline">Request More Info</Button>
            </>
          )}
          {isApproved && (
            <Button onClick={() => suspendMutation.mutate()} disabled={suspendMutation.isPending} variant="destructive">Suspend</Button>
          )}
          {isSuspended && (
            <Button onClick={() => reactivateMutation.mutate()} disabled={reactivateMutation.isPending} className="bg-green-600 hover:bg-green-700">Reactivate</Button>
          )}
          {!isPending && !isApproved && !isSuspended && (
            <p className="text-gray-500 text-sm">No actions available for status: {STATUS_LABELS[org.status]}</p>
          )}
        </div>
      </div>

      {auditLog && auditLog.length > 0 && (
        <div className="rounded-lg border bg-white p-6 shadow-sm">
          <h2 className="font-semibold text-gray-900 mb-3">Audit Log</h2>
          <ul className="space-y-2 text-sm">
            {auditLog.map((entry) => (
              <li key={entry.id} className="border-l-2 border-gray-200 pl-3">
                <span className="font-medium text-gray-900">{entry.action}</span>
                {entry.reason && <span className="text-gray-600"> — {entry.reason}</span>}
                <span className="ml-2 text-gray-400 text-xs">{new Date(entry.createdAt).toLocaleString()}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );
}
