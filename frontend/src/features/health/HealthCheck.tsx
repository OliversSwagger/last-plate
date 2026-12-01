import { useQuery } from "@tanstack/react-query";
import { healthService } from "@/services/api/healthService";

/**
 * Displays the backend health check response.
 * Shows a loading state while the request is in flight,
 * an error state if the backend is unreachable,
 * and the status details when successful.
 */
export function HealthCheck() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["health"],
    queryFn: healthService.check,
  });

  if (isLoading) {
    return (
      <div className="rounded-lg border bg-white p-6 shadow-sm">
        <p className="text-gray-500">Checking backend status…</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-6 shadow-sm">
        <h2 className="text-lg font-semibold text-red-800">Backend Unreachable</h2>
        <p className="mt-2 text-red-700">{error.message}</p>
        <p className="mt-1 text-sm text-red-600">
          Ensure the backend is running on localhost:8080.
        </p>
      </div>
    );
  }

  return (
    <div className="rounded-lg border bg-white p-6 shadow-sm">
      <h2 className="text-lg font-semibold text-gray-900">Backend Health Check</h2>
      <dl className="mt-4 space-y-2">
        <div className="flex gap-2">
          <dt className="font-medium text-gray-700">Status:</dt>
          <dd className="text-green-700 font-semibold">{data?.status}</dd>
        </div>
        <div className="flex gap-2">
          <dt className="font-medium text-gray-700">Application:</dt>
          <dd className="text-gray-900">{data?.application}</dd>
        </div>
        <div className="flex gap-2">
          <dt className="font-medium text-gray-700">Version:</dt>
          <dd className="text-gray-900">{data?.version}</dd>
        </div>
        <div className="flex gap-2">
          <dt className="font-medium text-gray-700">Timestamp:</dt>
          <dd className="text-gray-500 text-sm">{data?.timestamp}</dd>
        </div>
      </dl>
    </div>
  );
}
