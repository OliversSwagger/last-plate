import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { reportService } from "@/services/api/reportService";
import { Button } from "@/components/ui/button";
import {
  REPORT_STATUS_LABELS,
  TARGET_TYPE_LABELS,
  type Report,
  type ReportStatus,
} from "@/types/report";

type Tab = "reports" | "discrepancies" | "audit";

function ReportsTab() {
  const queryClient = useQueryClient();
  const [status, setStatus] = useState<ReportStatus | "">("OPEN");
  const [notes, setNotes] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);

  const { data, isLoading, error: loadError } = useQuery({
    queryKey: ["admin-reports", status],
    queryFn: () => reportService.adminList(status || undefined),
  });

  const refresh = () => {
    setError(null);
    queryClient.invalidateQueries({ queryKey: ["admin-reports"] });
    queryClient.invalidateQueries({ queryKey: ["admin-audit"] });
  };
  const onError = (e: Error) => setError(e.message);

  const review = useMutation({ mutationFn: (id: string) => reportService.adminReview(id), onSuccess: refresh, onError });
  const resolve = useMutation({
    mutationFn: (id: string) => reportService.adminResolve(id, notes[id]),
    onSuccess: refresh, onError,
  });
  const dismiss = useMutation({
    mutationFn: (id: string) => reportService.adminDismiss(id, notes[id]),
    onSuccess: refresh, onError,
  });

  const filters: Array<ReportStatus | ""> = ["OPEN", "UNDER_REVIEW", "RESOLVED", "DISMISSED", ""];

  function row(r: Report) {
    const closed = r.status === "RESOLVED" || r.status === "DISMISSED";
    return (
      <div key={r.id} className="rounded-lg border bg-white p-5 shadow-sm space-y-2">
        <div className="flex items-start justify-between">
          <div>
            <p className="font-semibold text-gray-900">{r.subject}</p>
            <p className="text-sm text-gray-500">
              {TARGET_TYPE_LABELS[r.targetType]}{r.targetId ? ` · ${r.targetId}` : ""}
            </p>
          </div>
          <span className="rounded-full bg-gray-100 px-2.5 py-0.5 text-xs font-medium text-gray-700">
            {REPORT_STATUS_LABELS[r.status]}
          </span>
        </div>
        <p className="text-sm text-gray-700 whitespace-pre-wrap">{r.description}</p>
        {r.resolutionNote && <p className="text-sm text-blue-900">Note: {r.resolutionNote}</p>}
        {!closed && (
          <div className="space-y-2 pt-1">
            <textarea rows={2} value={notes[r.id] ?? ""}
              onChange={(e) => setNotes((n) => ({ ...n, [r.id]: e.target.value }))}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
              placeholder="Note for the reporter (optional)" />
            <div className="flex gap-2">
              {r.status === "OPEN" && (
                <Button size="sm" variant="outline" onClick={() => review.mutate(r.id)}>Start review</Button>
              )}
              <Button size="sm" onClick={() => resolve.mutate(r.id)}>Resolve</Button>
              <Button size="sm" variant="outline" onClick={() => dismiss.mutate(r.id)}>Dismiss</Button>
            </div>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex gap-2 flex-wrap">
        {filters.map((f) => (
          <Button key={f || "all"} size="sm" variant={status === f ? "default" : "outline"}
            onClick={() => setStatus(f)}>
            {f ? REPORT_STATUS_LABELS[f] : "All"}
          </Button>
        ))}
      </div>
      {error && <p className="text-sm text-red-600">{error}</p>}
      {isLoading && <p className="text-gray-500">Loading…</p>}
      {loadError && <p className="text-red-600">{(loadError as Error).message}</p>}
      {data && data.content.length === 0 && (
        <div className="rounded-lg border bg-white p-8 text-center text-gray-500">No reports.</div>
      )}
      {data?.content.map(row)}
    </div>
  );
}

function DiscrepanciesTab() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["admin-discrepancies"],
    queryFn: reportService.adminDiscrepancies,
  });
  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;
  if (!data?.length) {
    return <div className="rounded-lg border bg-white p-8 text-center text-gray-500">No quantity discrepancies.</div>;
  }
  return (
    <div className="space-y-3">
      {data.map((h) => (
        <div key={h.id} className="rounded-lg border bg-white p-4 shadow-sm text-sm">
          <p className="font-medium text-gray-900">Handover {h.id.slice(0, 8)}</p>
          <p className="text-red-600">{h.discrepancyNote}</p>
          <p className="text-gray-500">
            Handed over {h.actualQuantityHandedOver} · received {h.actualQuantityReceived}
          </p>
        </div>
      ))}
    </div>
  );
}

function AuditTab() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["admin-audit"],
    queryFn: () => reportService.adminAuditEvents(),
  });
  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;
  return (
    <div className="rounded-lg border bg-white shadow-sm overflow-hidden">
      <table className="w-full text-sm">
        <thead className="bg-gray-50 border-b">
          <tr>
            <th className="px-4 py-2 text-left font-medium text-gray-700">When</th>
            <th className="px-4 py-2 text-left font-medium text-gray-700">Action</th>
            <th className="px-4 py-2 text-left font-medium text-gray-700">Target</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-gray-100">
          {data?.content.map((e) => (
            <tr key={e.id}>
              <td className="px-4 py-2 text-gray-600">{new Date(e.createdAt).toLocaleString()}</td>
              <td className="px-4 py-2 font-medium text-gray-900">{e.action}</td>
              <td className="px-4 py-2 text-gray-600">{e.targetType}{e.detail ? ` · ${e.detail}` : ""}</td>
            </tr>
          ))}
          {data?.content.length === 0 && (
            <tr><td colSpan={3} className="px-4 py-6 text-center text-gray-500">No audit events yet.</td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}

export function AdminTrustPage() {
  const [tab, setTab] = useState<Tab>("reports");
  const tabs: Array<{ id: Tab; label: string }> = [
    { id: "reports", label: "Reports" },
    { id: "discrepancies", label: "Discrepancies" },
    { id: "audit", label: "Audit log" },
  ];
  return (
    <div className="max-w-3xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-4">Trust and Safety</h1>
      <div className="flex gap-2 mb-6">
        {tabs.map((t) => (
          <Button key={t.id} size="sm" variant={tab === t.id ? "default" : "outline"} onClick={() => setTab(t.id)}>
            {t.label}
          </Button>
        ))}
      </div>
      {tab === "reports" && <ReportsTab />}
      {tab === "discrepancies" && <DiscrepanciesTab />}
      {tab === "audit" && <AuditTab />}
    </div>
  );
}
