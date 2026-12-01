package za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.time.Instant;
import java.util.UUID;

public record OrganisationSummaryResponse(
        UUID id,
        String name,
        PlatformRole platformRole,
        OrganisationStatus status,
        String city,
        String country,
        Instant createdAt
) {
    public static OrganisationSummaryResponse from(Organisation org) {
        return new OrganisationSummaryResponse(
                org.getId(), org.getName(), org.getPlatformRole(),
                org.getStatus(), org.getCity(), org.getCountry(), org.getCreatedAt()
        );
    }
}
