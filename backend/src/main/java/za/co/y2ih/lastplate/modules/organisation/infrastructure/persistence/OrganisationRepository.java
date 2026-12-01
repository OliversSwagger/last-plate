package za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.util.UUID;

public interface OrganisationRepository extends JpaRepository<Organisation, UUID> {

    Page<Organisation> findByStatus(OrganisationStatus status, Pageable pageable);

    long countByPlatformRoleAndStatus(PlatformRole platformRole, OrganisationStatus status);
}
