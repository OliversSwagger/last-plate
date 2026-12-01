import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { handoverService } from "@/services/api/handoverService";
import { organisationService } from "@/services/api/organisationService";
import { Button } from "@/components/ui/button";
import { HANDOVER_STATUS_LABELS, type Handover, type HandoverStatus } from "@/types/handover";
import { DELIVERY_LABELS } from "@/types/foodListing";

function statusClass(status: HandoverStatus): string {
  const map: Record<HandoverStatus, string> = {
    PENDING_FEE_ACCEPTANCE: "bg-orange-100 text-orange-800",
    PENDING_PROVIDER_CONFIRMATION: "bg-yellow-100 text-yellow-800",
    PENDING_CONSUMER_CONFIRMATION: "bg-blue-100 text-blue-800",
    COMPLETED: "bg-green-100 text-green-800",
    DISCREPANCY: "bg-red-100 text-red-700",
  };
  return map[status];
}

function HandoverCard({ handover, role }: { handover: Handover; role: "SERVICE_PROVIDER" | "SERVICE_CONSUMER" }) {
  const queryClient = useQueryClient();
  const [qty, setQty] = useState(0);
  const [notes, setNotes] = useState("");
  const [error, setError] = useState<string | null>(null);

  const onDone = () => {
    setError(null);
    queryClient.invalidateQueries({ queryKey: ["my-handovers"] });
  };
  const onError = (e: Error) => setError(e.message);

  const acceptFee = useMutation({ mutationFn: () => handoverService.acceptFee(handover.id), onSuccess: onDone, onError });
  const providerConfirm = useMutation({
    mutationFn: () => handoverService.confirmByProvider(handover.id, { actualQuantity: qty, notes: notes || undefined }),
    onSuccess: onDone, onError,
  });
  const consumerConfirm = useMutation({
    mutationFn: () => handoverService.confirmByConsumer(handover.id, { actualQuantity: qty, notes: notes || undefined }),
    onSuccess: onDone, onError,
  });

  const isProvider = role === "SERVICE_PROVIDER";
  const canAcceptFee = !isProvider && handover.status === "PENDING_FEE_ACCEPTANCE";
  const canProviderConfirm = isProvider && handover.status === "PENDING_PROVIDER_CONFIRMATION";
  const canConsumerConfirm = !isProvider && handover.status === "PENDING_CONSUMER_CONFIRMATION";

  return (
    <div className="rounded-lg border bg-white p-5 shadow-sm space-y-3">
      <div className="flex items-start justify-between">
        <div>
          <p className="font-medium text-gray-900">Handover {handover.id.slice(0, 8)}</p>
          <p className="text-sm text-gray-500">
            {DELIVERY_LABELS[handover.agreedArrangement]}
            {handover.agreedDeliveryFeeRands != null ? ` — R${handover.agreedDeliveryFeeRands}` : ""}
          </p>
        </div>
        <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${statusClass(handover.status)}`}>
          {HANDOVER_STATUS_LABELS[handover.status]}
        </span>
      </div>

      <div className="text-sm text-gray-600 grid grid-cols-2 gap-2">
        <div>Handed over: {handover.actualQuantityHandedOver ?? "—"}</div>
        <div>Received: {handover.actualQuantityReceived ?? "—"}</div>
      </div>

      {handover.discrepancyNote && (
        <p className="text-sm text-red-600">{handover.discrepancyNote}</p>
      )}

      {canAcceptFee && (
        <div className="rounded bg-yellow-50 border border-yellow-200 p-3 text-sm space-y-2">
          <p>
            The provider proposes a delivery fee of <strong>R{handover.agreedDeliveryFeeRands}</strong>.
            Payment is made directly to the provider, outside Last Plate.
          </p>
          <Button size="sm" onClick={() => acceptFee.mutate()} disabled={acceptFee.isPending}>
            Accept delivery fee
          </Button>
        </div>
      )}

      {(canProviderConfirm || canConsumerConfirm) && (
        <div className="space-y-2">
          <label className="block text-sm font-medium text-gray-700">
            {isProvider ? "Actual quantity handed over" : "Actual quantity received"}
          </label>
          <input type="number" min={0} value={qty} onChange={(e) => setQty(Number(e.target.value))}
            className="w-32 rounded-md border border-gray-300 px-3 py-2 text-sm" />
          <textarea rows={2} value={notes} onChange={(e) => setNotes(e.target.value)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" placeholder="Notes (optional)" />
          <Button size="sm"
            onClick={() => (isProvider ? providerConfirm.mutate() : consumerConfirm.mutate())}
            disabled={providerConfirm.isPending || consumerConfirm.isPending}>
            Confirm
          </Button>
        </div>
      )}

      {error && <p className="text-sm text-red-600">{error}</p>}
    </div>
  );
}

export function MyHandoversPage() {
  const { data: org } = useQuery({
    queryKey: ["my-organisation"],
    queryFn: organisationService.getMyOrganisation,
  });
  const { data: handovers, isLoading, error } = useQuery({
    queryKey: ["my-handovers"],
    queryFn: handoverService.getMyHandovers,
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;
  if (error) return <p className="text-red-600">{(error as Error).message}</p>;

  return (
    <div className="max-w-2xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Handovers</h1>
      {!handovers?.length && (
        <div className="rounded-lg border bg-white p-10 text-center text-gray-500">
          No handovers yet. A handover is created when a request is approved.
        </div>
      )}
      <div className="space-y-4">
        {org && handovers?.map((h) => <HandoverCard key={h.id} handover={h} role={org.platformRole} />)}
      </div>
    </div>
  );
}
