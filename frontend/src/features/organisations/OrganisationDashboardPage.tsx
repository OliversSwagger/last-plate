import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { organisationService } from "@/services/api/organisationService";
import { Button } from "@/components/ui/button";
import { STATUS_LABELS, ROLE_LABELS, type OrganisationStatus } from "@/types/organisation";

const STATUS_DESCRIPTIONS: Record<OrganisationStatus, string> = {
  PENDING_VERIFICATION: "Please submit your verification information so we can review your organisation.",
  PENDING_REVIEW: "Your verification information has been submitted and is under review by our team.",
  APPROVED: "Your organisation is approved and can use all platform features.",
  MORE_INFO_REQUIRED: "Our team needs additional information. Please update and resubmit your verification.",
  REJECTED: "Your organisation registration was not approved. Please contact support for more information.",
  SUSPENDED: "Your organisation account has been suspended. Please contact support.",
};

export function OrganisationDashboardPage() {
  const { data: org, isLoading, error } = useQuery({
    queryKey: ["my-organisation"],
    queryFn: organisationService.getMyOrganisation,
  });

  if (isLoading) return <p className="text-gray-500">Loading…</p>;

  if (error) {
    const isNotFound = (error as Error).message.toLowerCase().includes("no associated");
    if (isNotFound) {
      return (
        <div className="max-w-xl mx-auto text-center py-12">
          <h2 className="text-xl font-semibold text-gray-900 mb-4">No Organisation Yet</h2>
          <p className="text-gray-500 mb-6">You are not associated with an organisation.</p>
          <Link to="/organisations/new">
            <Button>Register an Organisation</Button>
          </Link>
        </div>
      );
    }
    return <p className="text-red-600">{(error as Error).message}</p>;
  }

  if (!org) return null;

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="rounded-lg border bg-white p-6 shadow-sm">
        <div className="flex items-start justify-between">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">{org.name}</h1>
            <p className="text-sm text-gray-500 mt-1">{ROLE_LABELS[org.platformRole]}</p>
          </div>
          <span className={`inline-flex items-center rounded-full px-3 py-1 text-sm font-medium ${statusBadgeClass(org.status)}`}>
            {STATUS_LABELS[org.status]}
          </span>
        </div>
        {org.description && <p className="mt-4 text-gray-700">{org.description}</p>}
        <div className="mt-4 grid grid-cols-2 gap-4 text-sm">
          <div><span className="font-medium text-gray-700">Email:</span> <span className="text-gray-600">{org.contactEmail}</span></div>
          {org.contactPhone && <div><span className="font-medium text-gray-700">Phone:</span> <span className="text-gray-600">{org.contactPhone}</span></div>}
          <div><span className="font-medium text-gray-700">City:</span> <span className="text-gray-600">{org.city}</span></div>
          <div><span className="font-medium text-gray-700">Country:</span> <span className="text-gray-600">{org.country}</span></div>
        </div>
      </div>

      <div className="rounded-lg border bg-blue-50 border-blue-200 p-4">
        <p className="text-blue-800 text-sm">{STATUS_DESCRIPTIONS[org.status]}</p>
        {(org.status === "PENDING_VERIFICATION" || org.status === "MORE_INFO_REQUIRED") && (
          <div className="mt-3">
            <Link to="/organisations/verify">
              <Button size="sm">Submit Verification Information</Button>
            </Link>
          </div>
        )}
      </div>

      {org.verification && (
        <div className="rounded-lg border bg-white p-6 shadow-sm">
          <h2 className="text-lg font-semibold text-gray-900 mb-4">Verification Information</h2>
          <dl className="space-y-2 text-sm">
            <div><dt className="font-medium text-gray-700">Primary Contact:</dt><dd className="text-gray-600">{org.verification.primaryContactName}</dd></div>
            {org.verification.organisationCategory && <div><dt className="font-medium text-gray-700">Category:</dt><dd className="text-gray-600">{org.verification.organisationCategory}</dd></div>}
            {org.verification.registrationNumber && <div><dt className="font-medium text-gray-700">Registration #:</dt><dd className="text-gray-600">{org.verification.registrationNumber}</dd></div>}
            <div><dt className="font-medium text-gray-700">Activities:</dt><dd className="text-gray-600">{org.verification.activitiesDescription}</dd></div>
          </dl>
        </div>
      )}
    </div>
  );
}

function statusBadgeClass(status: OrganisationStatus): string {
  const map: Record<OrganisationStatus, string> = {
    PENDING_VERIFICATION: "bg-yellow-100 text-yellow-800",
    PENDING_REVIEW: "bg-blue-100 text-blue-800",
    APPROVED: "bg-green-100 text-green-800",
    MORE_INFO_REQUIRED: "bg-orange-100 text-orange-800",
    REJECTED: "bg-red-100 text-red-800",
    SUSPENDED: "bg-gray-100 text-gray-800",
  };
  return map[status];
}
