import { useQuery } from "@tanstack/react-query";
import { reportService } from "@/services/api/reportService";

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div className="rounded-lg border bg-white p-5 shadow-sm">
      <p className="text-3xl font-bold text-gray-900">{value}</p>
      <p className="mt-1 text-sm text-gray-500">{label}</p>
    </div>
  );
}

export function ImpactReportPage() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["impact-report"],
    queryFn: reportService.getImpact,
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;
  if (!data) return null;

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Platform Impact</h1>

      <div className="grid gap-4 sm:grid-cols-3">
        <Stat label="Completed handovers" value={data.completedHandovers} />
        <Stat label="Approved requests" value={data.approvedRequests} />
        <Stat label="Food listings created" value={data.totalListings} />
        <Stat label="Donation requests" value={data.totalRequests} />
        <Stat label="Approved providers" value={data.approvedServiceProviders} />
        <Stat label="Approved recipients" value={data.approvedServiceConsumers} />
      </div>

      <div className="rounded-lg border bg-white p-5 shadow-sm">
        <h2 className="font-semibold text-gray-900 mb-1">Food confirmed as received</h2>
        <p className="text-sm text-gray-500 mb-3">
          Quantities are shown in the unit the provider recorded and are not combined across units.
        </p>
        {data.quantityReceivedByUnit.length === 0 ? (
          <p className="text-sm text-gray-500">No completed handovers yet.</p>
        ) : (
          <ul className="space-y-1 text-sm">
            {data.quantityReceivedByUnit.map((q) => (
              <li key={q.unit}><span className="font-semibold">{q.quantity}</span> {q.unit}</li>
            ))}
          </ul>
        )}
        {data.handoversWithDiscrepancy > 0 && (
          <p className="mt-3 text-sm text-orange-700">
            {data.handoversWithDiscrepancy} completed handover(s) had differing quantities and may be under review.
          </p>
        )}
      </div>

      <p className="text-xs text-gray-400">Generated {new Date(data.generatedAt).toLocaleString()}</p>
    </div>
  );
}
