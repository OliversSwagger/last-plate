import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { organisationService } from "@/services/api/organisationService";
import { Button } from "@/components/ui/button";
import type { SubmitVerificationRequest } from "@/types/organisation";

export function SubmitVerificationPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [form, setForm] = useState<SubmitVerificationRequest>({
    organisationCategory: "",
    registrationNumber: "",
    primaryContactName: "",
    activitiesDescription: "",
  });
  const [errors, setErrors] = useState<Partial<Record<keyof SubmitVerificationRequest, string>>>({});

  const mutation = useMutation({
    mutationFn: organisationService.submitVerification,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["my-organisation"] });
      navigate("/organisations/dashboard");
    },
  });

  function validate(): boolean {
    const newErrors: typeof errors = {};
    if (!form.primaryContactName.trim()) newErrors.primaryContactName = "Primary contact name is required";
    if (!form.activitiesDescription.trim()) newErrors.activitiesDescription = "Activities description is required";
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (validate()) mutation.mutate(form);
  }

  return (
    <div className="max-w-xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-2">Submit Verification Information</h1>
      <p className="text-gray-500 mb-6">Help us verify your organisation so we can approve your account.</p>
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label htmlFor="category" className="block text-sm font-medium text-gray-700 mb-1">Organisation Type / Category</label>
          <input id="category" type="text" value={form.organisationCategory ?? ""} onChange={(e) => setForm((f) => ({ ...f, organisationCategory: e.target.value }))} className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" placeholder="e.g. Restaurant, Supermarket, NPO" />
        </div>
        <div>
          <label htmlFor="regNo" className="block text-sm font-medium text-gray-700 mb-1">Registration Number (if applicable)</label>
          <input id="regNo" type="text" value={form.registrationNumber ?? ""} onChange={(e) => setForm((f) => ({ ...f, registrationNumber: e.target.value }))} className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
        </div>
        <div>
          <label htmlFor="contact" className="block text-sm font-medium text-gray-700 mb-1">Primary Contact Name *</label>
          <input id="contact" type="text" value={form.primaryContactName} onChange={(e) => setForm((f) => ({ ...f, primaryContactName: e.target.value }))} className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" />
          {errors.primaryContactName && <p className="mt-1 text-sm text-red-600">{errors.primaryContactName}</p>}
        </div>
        <div>
          <label htmlFor="activities" className="block text-sm font-medium text-gray-700 mb-1">Description of Activities *</label>
          <textarea id="activities" rows={5} value={form.activitiesDescription} onChange={(e) => setForm((f) => ({ ...f, activitiesDescription: e.target.value }))} className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500" placeholder="Describe what your organisation does and how you plan to use Last Plate…" />
          {errors.activitiesDescription && <p className="mt-1 text-sm text-red-600">{errors.activitiesDescription}</p>}
        </div>
        {mutation.isError && <p className="text-red-600 text-sm">{(mutation.error as Error).message}</p>}
        <Button type="submit" className="w-full" disabled={mutation.isPending}>
          {mutation.isPending ? "Submitting…" : "Submit Verification"}
        </Button>
      </form>
    </div>
  );
}
