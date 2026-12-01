import { useState } from "react";
import { Link } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import { organisationService } from "@/services/api/organisationService";
import { STATUS_LABELS, ROLE_LABELS, type OrganisationStatus } from "@/types/organisation";
import { Button } from "@/components/ui/button";

const STATUS_OPTIONS: Array<{ value: OrganisationStatus | ""; label: string }> = [
  { value: "", label: "All" },
  { value: "PENDING_REVIEW", label: "Pending Review" },
  { value: "APPROVED", label: "Approved" },
  { value: "MORE_INFO_REQUIRED", label: "More Info Required" },
  { value: "REJECTED", label: "Rejected" },
  { value: "SUSPENDED", label: "Suspended" },
  { value: "PENDING_VERIFICATION", label: "Pending Verification" },
];

export function AdminOrganisationListPage() {
  const [statusFilter, setStatusFilter] = useState<OrganisationStatus | "">("");

  const { data, isLoading, error } = useQuery({
    queryKey: ["admin-organisations", statusFilter],
    queryFn: () => organisationService.adminListOrganisations(statusFilter || undefined),
  });

  return (
    <div>
      <h1 className="text-2xl font-bold text-gray-900 mb-6">Organisation Management</h1>
      <div className="flex gap-2 mb-4 flex-wrap">
        {STATUS_OPTIONS.map((opt) => (
          <Button
            key={opt.value}
            variant={statusFilter === opt.value ? "default" : "outline"}
            size="sm"
            onClick={() => setStatusFilter(opt.value as OrganisationStatus | "")}
          >
            {opt.label}
          </Button>
        ))}
      </div>
      {isLoading && <p className="text-gray-500">Loading…</p>}
      {error && <p className="text-red-600">{(error as Error).message}</p>}
      {data && (
        <div className="rounded-lg border bg-white overflow-hidden">
          <table className="w-full text-sm">
            <thead className="bg-gray-50 border-b">
              <tr>
                <th className="px-4 py-3 text-left font-medium text-gray-700">Name</th>
                <th className="px-4 py-3 text-left font-medium text-gray-700">Role</th>
                <th className="px-4 py-3 text-left font-medium text-gray-700">Status</th>
                <th className="px-4 py-3 text-left font-medium text-gray-700">City</th>
                <th className="px-4 py-3 text-left font-medium text-gray-700">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {data.content.map((org) => (
                <tr key={org.id} className="hover:bg-gray-50">
                  <td className="px-4 py-3 font-medium text-gray-900">{org.name}</td>
                  <td className="px-4 py-3 text-gray-600">{ROLE_LABELS[org.platformRole]}</td>
                  <td className="px-4 py-3">
                    <span className="rounded-full bg-gray-100 px-2 py-0.5 text-xs font-medium text-gray-700">
                      {STATUS_LABELS[org.status]}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-gray-600">{org.city}</td>
                  <td className="px-4 py-3">
                    <Link to={`/admin/organisations/${org.id}`} className="text-blue-600 hover:underline">
                      Review
                    </Link>
                  </td>
                </tr>
              ))}
              {data.content.length === 0 && (
                <tr>
                  <td colSpan={5} className="px-4 py-6 text-center text-gray-500">No organisations found.</td>
                </tr>
              )}
            </tbody>
          </table>
          <div className="px-4 py-3 border-t text-sm text-gray-500">
            {data.totalElements} organisation{data.totalElements !== 1 ? "s" : ""}
          </div>
        </div>
      )}
    </div>
  );
}
