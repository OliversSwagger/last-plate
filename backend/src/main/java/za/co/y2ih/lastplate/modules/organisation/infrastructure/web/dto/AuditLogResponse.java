package za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationAuditLog;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        String action,
        String reason,
        Instant createdAt
) {
    public static AuditLogResponse from(OrganisationAuditLog log) {
        return new AuditLogResponse(log.getId(), log.getAction(), log.getReason(), log.getCreatedAt());
    }
}
