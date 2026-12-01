package za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationVerification;

import java.util.Optional;
import java.util.UUID;

public interface OrganisationVerificationRepository extends JpaRepository<OrganisationVerification, UUID> {

    Optional<OrganisationVerification> findByOrganisationId(UUID organisationId);
}
