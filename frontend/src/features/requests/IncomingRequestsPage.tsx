import { useParams, useNavigate } from "react-router-dom";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { donationRequestService } from "@/services/api/donationRequestService";
import { foodListingService } from "@/services/api/foodListingService";
import { Button } from "@/components/ui/button";
import { REQUEST_STATUS_LABELS, type RequestStatus } from "@/types/donationRequest";
import { useState } from "react";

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

export function IncomingRequestsPage() {
  const { listingId } = useParams<{ listingId: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [rejectId, setRejectId] = useState<string | null>(null);
  const [rejectReason, setRejectReason] = useState("");

  const { data: listing } = useQuery({
    queryKey: ["food-listing", listingId],
    queryFn: () => foodListingService.getById(listingId!),
    enabled: !!listingId,
  });

  const { data: requests, isLoading, error } = useQuery({
    queryKey: ["incoming-requests", listingId],
    queryFn: () => donationRequestService.getForListing(listingId!),
    enabled: !!listingId,
  });

  const approveMutation = useMutation({
    mutationFn: (id: string) => donationRequestService.approve(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["incoming-requests", listingId] }),
  });

  const rejectMutation = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      donationRequestService.reject(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["incoming-requests", listingId] });
      setRejectId(null);
      setRejectReason("");
    },
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  return (
    <div className="max-w-2xl mx-auto">
      <div className="flex items-center gap-4 mb-6">
        <button onClick={() => navigate(-1)} className="text-blue-600 hover:underline text-sm">← Back</button>
        <h1 className="text-2xl font-bold text-gray-900">
          Requests for: {listing?.title ?? "…"}
        </h1>
      </div>

      {listing && (
        <div className="rounded bg-gray-50 border p-3 text-sm mb-6">
          <span className="font-medium">{listing.quantityRemaining} {listing.unitOfMeasurement}</span> remaining
          {" · "}Deadline {new Date(listing.collectionDeadline).toLocaleDateString()}
        </div>
      )}

      {!requests?.length && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          No requests yet for this listing.
        </div>
      )}

      <div className="space-y-4">
        {requests?.map((req) => (
          <div key={req.id} className="rounded-lg border bg-white p-5 shadow-sm">
            <div className="flex items-start justify-between">
              <div>
                <p className="font-medium text-gray-900">{req.requestedQuantity} units requested</p>
                <p className="text-sm text-gray-500">Arrangement: {req.proposedArrangement?.replace(/_/g, " ")}</p>
                {req.notes && <p className="text-sm text-gray-500 mt-1">Notes: {req.notes}</p>}
                <p className="text-xs text-gray-400 mt-1">{new Date(req.createdAt).toLocaleString()}</p>
              </div>
              <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${statusClass(req.status)}`}>
                {REQUEST_STATUS_LABELS[req.status]}
              </span>
            </div>

            {req.status === "PENDING" && (
              <div className="mt-4 space-y-3">
                <div className="flex gap-2">
                  <Button
                    size="sm"
                    onClick={() => approveMutation.mutate(req.id)}
                    disabled={approveMutation.isPending}
                    className="bg-green-600 hover:bg-green-700"
                  >
                    Approve
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    onClick={() => setRejectId(req.id)}
                  >
                    Reject
                  </Button>
                </div>

                {rejectId === req.id && (
                  <div className="space-y-2">
                    <textarea
                      rows={2}
                      value={rejectReason}
                      onChange={(e) => setRejectReason(e.target.value)}
                      className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
                      placeholder="Reason for rejection (optional)…"
                    />
                    <div className="flex gap-2">
                      <Button
                        size="sm"
                        variant="destructive"
                        onClick={() => rejectMutation.mutate({ id: req.id, reason: rejectReason })}
                        disabled={rejectMutation.isPending}
                      >
                        Confirm Reject
                      </Button>
                      <Button size="sm" variant="outline" onClick={() => setRejectId(null)}>
                        Cancel
                      </Button>
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}
