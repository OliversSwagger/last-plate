import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { reportService } from "@/services/api/reportService";
import { Button } from "@/components/ui/button";
import { TARGET_TYPE_LABELS, type ReportTargetType } from "@/types/report";

const TARGET_TYPES = Object.keys(TARGET_TYPE_LABELS) as ReportTargetType[];

export function SubmitReportPage() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [targetType, setTargetType] = useState<ReportTargetType>(
    (params.get("type") as ReportTargetType) || "OTHER"
  );
  const [targetId, setTargetId] = useState(params.get("target") ?? "");
  const [subject, setSubject] = useState("");
  const [description, setDescription] = useState("");
  const [error, setError] = useState<string | null>(null);

  const mutation = useMutation({
    mutationFn: reportService.submit,
    onSuccess: () => navigate("/reports/my"),
    onError: (e: Error) => setError(e.message),
  });

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!subject.trim() || !description.trim()) {
      setError("Subject and description are required.");
      return;
    }
    if (targetType !== "OTHER" && !targetId.trim()) {
      setError("Please provide the reference (id) of what you are reporting.");
      return;
    }
    setError(null);
    mutation.mutate({
      targetType,
      targetId: targetType === "OTHER" ? undefined : targetId.trim(),
      subject: subject.trim(),
      description: description.trim(),
    });
  }

  return (
    <div className="max-w-xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-2">Report a Problem</h1>
      <p className="text-gray-500 mb-6">
        Tell us about a safety concern, a dispute or a problem with a donation. An administrator will review it.
      </p>
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">What is this about? *</label>
          <select value={targetType} onChange={(e) => setTargetType(e.target.value as ReportTargetType)}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm">
            {TARGET_TYPES.map((t) => <option key={t} value={t}>{TARGET_TYPE_LABELS[t]}</option>)}
          </select>
        </div>
        {targetType !== "OTHER" && (
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Reference (id) *</label>
            <input type="text" value={targetId} onChange={(e) => setTargetId(e.target.value)}
              className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm"
              placeholder="Paste the id shown in the page address or details" />
          </div>
        )}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Subject *</label>
          <input type="text" value={subject} onChange={(e) => setSubject(e.target.value)} maxLength={255}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Description *</label>
          <textarea rows={5} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={5000}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm" />
        </div>
        {error && <p className="text-sm text-red-600">{error}</p>}
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? "Submitting…" : "Submit report"}
        </Button>
      </form>
    </div>
  );
}
