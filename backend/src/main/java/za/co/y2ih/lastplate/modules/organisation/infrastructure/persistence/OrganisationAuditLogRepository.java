package za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationAuditLog;

import java.util.List;
import java.util.UUID;

public interface OrganisationAuditLogRepository extends JpaRepository<OrganisationAuditLog, UUID> {

    List<OrganisationAuditLog> findByOrganisationIdOrderByCreatedAtDesc(UUID organisationId);
}
