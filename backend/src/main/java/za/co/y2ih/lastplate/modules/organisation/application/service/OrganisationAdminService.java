package za.co.y2ih.lastplate.modules.organisation.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.infrastructure.email.NotificationRequestedEvent;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationNotFoundException;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationAuditLog;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationAuditLogRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;

import java.util.List;
import java.util.UUID;

@Service
public class OrganisationAdminService {

    private static final Logger log = LoggerFactory.getLogger(OrganisationAdminService.class);

    private final OrganisationRepository organisationRepository;
    private final OrganisationAuditLogRepository auditLogRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrganisationAdminService(
            OrganisationRepository organisationRepository,
            OrganisationAuditLogRepository auditLogRepository,
            ApplicationEventPublisher eventPublisher) {
        this.organisationRepository = organisationRepository;
        this.auditLogRepository = auditLogRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public Page<Organisation> listOrganisations(OrganisationStatus status, Pageable pageable) {
        if (status != null) {
            return organisationRepository.findByStatus(status, pageable);
        }
        return organisationRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Organisation getOrganisation(UUID id) {
        return organisationRepository.findById(id)
                .orElseThrow(() -> new OrganisationNotFoundException(id));
    }

    @Transactional
    public Organisation approveOrganisation(UUID id, User admin) {
        requireAdmin(admin);
        Organisation org = getOrganisation(id);
        validateTransition(org, OrganisationStatus.PENDING_REVIEW, OrganisationStatus.APPROVED);
        org.transitionTo(OrganisationStatus.APPROVED);
        audit(org, admin, "APPROVED", null);
        log.info("Organisation {} approved by admin {}", id, admin.getId());
        notifyOrganisation(org, "ORGANISATION_APPROVED", "Your Last Plate organisation was approved",
                "Your organisation \"" + org.getName() + "\" has been approved. You can now use the platform.");
        return org;
    }

    @Transactional
    public Organisation rejectOrganisation(UUID id, User admin, String reason) {
        requireAdmin(admin);
        Organisation org = getOrganisation(id);
        validateTransition(org, OrganisationStatus.PENDING_REVIEW, OrganisationStatus.REJECTED);
        org.transitionTo(OrganisationStatus.REJECTED);
        audit(org, admin, "REJECTED", reason);
        log.info("Organisation {} rejected by admin {}", id, admin.getId());
        notifyOrganisation(org, "ORGANISATION_REJECTED", "Your Last Plate registration was not approved",
                "Your organisation \"" + org.getName() + "\" was not approved." + reasonSuffix(reason));
        return org;
    }

    @Transactional
    public Organisation requestMoreInfo(UUID id, User admin, String note) {
        requireAdmin(admin);
        Organisation org = getOrganisation(id);
        validateTransition(org, OrganisationStatus.PENDING_REVIEW, OrganisationStatus.MORE_INFO_REQUIRED);
        org.transitionTo(OrganisationStatus.MORE_INFO_REQUIRED);
        audit(org, admin, "MORE_INFO_REQUIRED", note);
        log.info("More info requested for organisation {} by admin {}", id, admin.getId());
        notifyOrganisation(org, "ORGANISATION_MORE_INFO", "Last Plate needs more information",
                "We need more information to review \"" + org.getName() + "\"." + reasonSuffix(note));
        return org;
    }

    @Transactional
    public Organisation suspendOrganisation(UUID id, User admin, String reason) {
        requireAdmin(admin);
        Organisation org = getOrganisation(id);
        if (!OrganisationStatus.APPROVED.equals(org.getStatus())) {
            throw new IllegalStateException("Only APPROVED organisations can be suspended");
        }
        org.transitionTo(OrganisationStatus.SUSPENDED);
        audit(org, admin, "SUSPENDED", reason);
        log.info("Organisation {} suspended by admin {}", id, admin.getId());
        notifyOrganisation(org, "ORGANISATION_SUSPENDED", "Your Last Plate organisation was suspended",
                "Your organisation \"" + org.getName() + "\" has been suspended." + reasonSuffix(reason));
        return org;
    }

    @Transactional
    public Organisation reactivateOrganisation(UUID id, User admin) {
        requireAdmin(admin);
        Organisation org = getOrganisation(id);
        if (!OrganisationStatus.SUSPENDED.equals(org.getStatus())) {
            throw new IllegalStateException("Only SUSPENDED organisations can be reactivated");
        }
        org.transitionTo(OrganisationStatus.APPROVED);
        audit(org, admin, "REACTIVATED", null);
        log.info("Organisation {} reactivated by admin {}", id, admin.getId());
        notifyOrganisation(org, "ORGANISATION_REACTIVATED", "Your Last Plate organisation was reactivated",
                "Your organisation \"" + org.getName() + "\" is active again.");
        return org;
    }

    @Transactional(readOnly = true)
    public List<OrganisationAuditLog> getAuditLog(UUID organisationId) {
        return auditLogRepository.findByOrganisationIdOrderByCreatedAtDesc(organisationId);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private void requireAdmin(User user) {
        if (!user.isAdmin()) {
            throw new AccessDeniedException("Administrator access required");
        }
    }

    private void validateTransition(Organisation org,
                                    OrganisationStatus expectedCurrent,
                                    OrganisationStatus target) {
        if (!expectedCurrent.equals(org.getStatus())) {
            throw new IllegalStateException(
                    "Cannot transition to " + target + " from " + org.getStatus());
        }
    }

    private void audit(Organisation org, User admin, String action, String reason) {
        auditLogRepository.save(new OrganisationAuditLog(org, admin, action, reason));
    }

    private void notifyOrganisation(Organisation org, String type, String subject, String body) {
        eventPublisher.publishEvent(new NotificationRequestedEvent(org.getId(), type, subject, body));
    }

    private String reasonSuffix(String reason) {
        return (reason == null || reason.isBlank()) ? "" : " Note from the reviewer: " + reason;
    }
}
