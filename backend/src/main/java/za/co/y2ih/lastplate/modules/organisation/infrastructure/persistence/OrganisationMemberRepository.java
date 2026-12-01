package za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationMember;

import java.util.Optional;
import java.util.UUID;

public interface OrganisationMemberRepository extends JpaRepository<OrganisationMember, UUID> {

    @Query("SELECT m FROM OrganisationMember m JOIN FETCH m.organisation WHERE m.user.id = :userId")
    Optional<OrganisationMember> findByUserId(@Param("userId") UUID userId);

    boolean existsByUserId(UUID userId);
}
