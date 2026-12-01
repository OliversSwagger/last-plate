package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.Report;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportStatus;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportTargetType;

import java.time.Instant;
import java.util.UUID;

public record ReportResponse(
        UUID id,
        UUID reporterOrganisationId,
        ReportTargetType targetType,
        UUID targetId,
        String subject,
        String description,
        ReportStatus status,
        String resolutionNote,
        Instant createdAt,
        Instant updatedAt
) {
    public static ReportResponse from(Report r) {
        return new ReportResponse(r.getId(), r.getReporterOrganisationId(), r.getTargetType(),
                r.getTargetId(), r.getSubject(), r.getDescription(), r.getStatus(),
                r.getResolutionNote(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
