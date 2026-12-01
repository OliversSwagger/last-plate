package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.AuditEvent;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        UUID actorUserId,
        String action,
        String targetType,
        UUID targetId,
        String detail,
        Instant createdAt
) {
    public static AuditEventResponse from(AuditEvent e) {
        return new AuditEventResponse(e.getId(), e.getActorUserId(), e.getAction(),
                e.getTargetType(), e.getTargetId(), e.getDetail(), e.getCreatedAt());
    }
}
