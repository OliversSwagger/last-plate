package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.AuditEvent;

import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
}
