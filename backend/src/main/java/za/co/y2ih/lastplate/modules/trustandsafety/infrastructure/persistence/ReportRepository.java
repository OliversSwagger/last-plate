package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.Report;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportStatus;

import java.util.List;
import java.util.UUID;

public interface ReportRepository extends JpaRepository<Report, UUID> {

    Page<Report> findByStatus(ReportStatus status, Pageable pageable);

    List<Report> findByReporterOrganisationIdOrderByCreatedAtDesc(UUID reporterOrganisationId);
}
