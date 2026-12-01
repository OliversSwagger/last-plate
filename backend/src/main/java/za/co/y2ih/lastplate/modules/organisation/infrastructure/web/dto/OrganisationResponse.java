package za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationVerification;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;

import java.time.Instant;
import java.util.UUID;

public record OrganisationResponse(
        UUID id,
        String name,
        String description,
        PlatformRole platformRole,
        OrganisationStatus status,
        String contactEmail,
        String contactPhone,
        String addressLine1,
        String addressLine2,
        String city,
        String country,
        Instant createdAt,
        VerificationSummary verification
) {
    public record VerificationSummary(
            String organisationCategory,
            String registrationNumber,
            String primaryContactName,
            String activitiesDescription,
            Instant submittedAt
    ) {}

    public static OrganisationResponse from(Organisation org, OrganisationVerification verification) {
        VerificationSummary verificationSummary = verification == null ? null : new VerificationSummary(
                verification.getOrganisationCategory(),
                verification.getRegistrationNumber(),
                verification.getPrimaryContactName(),
                verification.getActivitiesDescription(),
                verification.getSubmittedAt()
        );
        return new OrganisationResponse(
                org.getId(), org.getName(), org.getDescription(),
                org.getPlatformRole(), org.getStatus(),
                org.getContactEmail(), org.getContactPhone(),
                org.getAddressLine1(), org.getAddressLine2(),
                org.getCity(), org.getCountry(), org.getCreatedAt(),
                verificationSummary
        );
    }
}
