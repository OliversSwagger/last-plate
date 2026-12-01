import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { reportService } from "@/services/api/reportService";
import { Button } from "@/components/ui/button";
import { REPORT_STATUS_LABELS, TARGET_TYPE_LABELS } from "@/types/report";

export function MyReportsPage() {
  const { data: reports, isLoading, error } = useQuery({
    queryKey: ["my-reports"],
    queryFn: reportService.getMyReports,
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  return (
    <div className="max-w-2xl mx-auto">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold text-gray-900">My Reports</h1>
        <Link to="/reports/new"><Button>Report a problem</Button></Link>
      </div>

      {!reports?.length && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          You have not submitted any reports.
        </div>
      )}

      <div className="space-y-4">
        {reports?.map((r) => (
          <div key={r.id} className="rounded-lg border bg-white p-5 shadow-sm">
            <div className="flex items-start justify-between">
              <div>
                <p className="font-semibold text-gray-900">{r.subject}</p>
                <p className="text-sm text-gray-500">{TARGET_TYPE_LABELS[r.targetType]}</p>
              </div>
              <span className="rounded-full bg-gray-100 px-2.5 py-0.5 text-xs font-medium text-gray-700">
                {REPORT_STATUS_LABELS[r.status]}
              </span>
            </div>
            <p className="mt-2 text-sm text-gray-700 whitespace-pre-wrap">{r.description}</p>
            {r.resolutionNote && (
              <p className="mt-3 rounded bg-blue-50 border border-blue-200 p-3 text-sm text-blue-900">
                Administrator note: {r.resolutionNote}
              </p>
            )}
            <p className="mt-2 text-xs text-gray-400">{new Date(r.createdAt).toLocaleString()}</p>
          </div>
        ))}
      </div>
    </div>
  );
}
