import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { donationRequestService } from "@/services/api/donationRequestService";
import { Button } from "@/components/ui/button";
import { REQUEST_STATUS_LABELS, type RequestStatus } from "@/types/donationRequest";

function statusClass(status: RequestStatus): string {
  const map: Record<RequestStatus, string> = {
    PENDING: "bg-yellow-100 text-yellow-800",
    APPROVED: "bg-green-100 text-green-800",
    REJECTED: "bg-red-100 text-red-700",
    CANCELLED: "bg-gray-100 text-gray-600",
    COMPLETED: "bg-blue-100 text-blue-800",
  };
  return map[status];
}

export function MyRequestsPage() {
  const queryClient = useQueryClient();

  const { data: requests, isLoading, error } = useQuery({
    queryKey: ["my-donation-requests"],
    queryFn: donationRequestService.getMyRequests,
  });

  const cancelMutation = useMutation({
    mutationFn: (id: string) => donationRequestService.cancel(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["my-donation-requests"] }),
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">My Donation Requests</h1>

      {!requests?.length && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          <p className="mb-4">No requests yet.</p>
          <Link to="/donations"><Button>Browse available food</Button></Link>
        </div>
      )}

      <div className="space-y-4">
        {requests?.map((req) => (
          <div key={req.id} className="rounded-lg border bg-white p-5 shadow-sm">
            <div className="flex items-start justify-between">
              <div>
                <Link to={`/donations/${req.listingId}`} className="font-semibold text-gray-900 hover:underline">
                  {req.listingTitle}
                </Link>
                <p className="text-sm text-gray-500 mt-0.5">
                  {req.requestedQuantity} units requested
                  {req.approvedQuantity != null ? ` · ${req.approvedQuantity} approved` : ""}
                </p>
              </div>
              <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${statusClass(req.status)}`}>
                {REQUEST_STATUS_LABELS[req.status]}
              </span>
            </div>

            {req.status === "APPROVED" && req.exactAddress && (
              <div className="mt-3 rounded bg-green-50 border border-green-200 p-3 text-sm">
                <p className="font-medium text-green-800">Collection Address</p>
                <p className="text-green-700">{req.exactAddress}</p>
              </div>
            )}

            {req.rejectionReason && (
              <p className="mt-2 text-sm text-red-600">Reason: {req.rejectionReason}</p>
            )}

            {req.notes && (
              <p className="mt-2 text-sm text-gray-500">Notes: {req.notes}</p>
            )}

            <p className="mt-2 text-xs text-gray-400">
              Submitted {new Date(req.createdAt).toLocaleDateString()}
            </p>

            {(req.status === "PENDING" || req.status === "APPROVED") && (
              <div className="mt-3">
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => cancelMutation.mutate(req.id)}
                  disabled={cancelMutation.isPending}
                >
                  Cancel Request
                </Button>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
