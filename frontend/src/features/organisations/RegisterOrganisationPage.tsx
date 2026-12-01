import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { organisationService } from "@/services/api/organisationService";
import { Button } from "@/components/ui/button";
import type { PlatformRole, RegisterOrganisationRequest } from "@/types/organisation";

export function RegisterOrganisationPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState<RegisterOrganisationRequest>({
    name: "",
    description: "",
    platformRole: "SERVICE_PROVIDER",
    contactEmail: "",
    contactPhone: "",
    addressLine1: "",
    city: "",
    country: "South Africa",
  });
  const [errors, setErrors] = useState<Partial<Record<keyof RegisterOrganisationRequest, string>>>({});

  const mutation = useMutation({
    mutationFn: organisationService.register,
    onSuccess: () => navigate("/organisations/dashboard"),
  });

  function validate(): boolean {
    const newErrors: typeof errors = {};
    if (!form.name.trim()) newErrors.name = "Organisation name is required";
    if (!form.contactEmail.trim()) newErrors.contactEmail = "Contact email is required";
    if (!form.city.trim()) newErrors.city = "City is required";
    if (!form.country.trim()) newErrors.country = "Country is required";
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (validate()) mutation.mutate(form);
  }

  function field(id: keyof RegisterOrganisationRequest, label: string, type = "text") {
    return (
      <div>
        <label htmlFor={id} className="block text-sm font-medium text-gray-700 mb-1">{label}</label>
        <input
          id={id}
          type={type}
          value={(form[id] as string) ?? ""}
          onChange={(e) => setForm((f) => ({ ...f, [id]: e.target.value }))}
          className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
        {errors[id] && <p className="mt-1 text-sm text-red-600">{errors[id]}</p>}
      </div>
    );
  }

  return (
    <div className="max-w-xl mx-auto">
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Register Your Organisation</h1>
      <form onSubmit={handleSubmit} className="space-y-4">
        {field("name", "Organisation Name *")}
        <fieldset>
          <legend className="block text-sm font-medium text-gray-700 mb-1">Platform Role *</legend>
          <div className="flex gap-4">
            {(["SERVICE_PROVIDER", "SERVICE_CONSUMER"] as PlatformRole[]).map((role) => (
              <label key={role} className="flex items-center gap-2 cursor-pointer">
                <input
                  type="radio"
                  name="platformRole"
                  value={role}
                  checked={form.platformRole === role}
                  onChange={() => setForm((f) => ({ ...f, platformRole: role }))}
                />
                <span className="text-sm">
                  {role === "SERVICE_PROVIDER" ? "Service Provider (donate food)" : "Service Consumer (receive food)"}
                </span>
              </label>
            ))}
          </div>
        </fieldset>
        <div>
          <label htmlFor="description" className="block text-sm font-medium text-gray-700 mb-1">Description</label>
          <textarea
            id="description"
            rows={3}
            value={form.description ?? ""}
            onChange={(e) => setForm((f) => ({ ...f, description: e.target.value }))}
            className="w-full rounded-md border border-gray-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
          />
        </div>
        {field("contactEmail", "Contact Email *", "email")}
        {field("contactPhone", "Contact Phone")}
        {field("addressLine1", "Street Address")}
        {field("city", "City *")}
        {field("country", "Country *")}
        {mutation.isError && (
          <p className="text-red-600 text-sm">{(mutation.error as Error).message}</p>
        )}
        <Button type="submit" className="w-full" disabled={mutation.isPending}>
          {mutation.isPending ? "Registering…" : "Register Organisation"}
        </Button>
      </form>
    </div>
  );
}
