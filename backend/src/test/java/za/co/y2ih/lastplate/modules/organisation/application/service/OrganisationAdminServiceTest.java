package za.co.y2ih.lastplate.modules.organisation.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationAuditLogRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganisationAdminServiceTest {

    @Mock
    private OrganisationRepository organisationRepository;
    @Mock
    private OrganisationAuditLogRepository auditLogRepository;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private OrganisationAdminService service;

    private User adminUser;
    private User nonAdminUser;
    private Organisation pendingOrg;

    @BeforeEach
    void setUp() {
        adminUser = new User("admin-sub", "admin@lastplate.co.za", "Admin");
        // Set admin via reflection since the field is set in DB normally —
        // for the test, use a subclass override approach via a helper
        nonAdminUser = new User("user-sub", "user@example.com", "User");
        pendingOrg = buildOrg(OrganisationStatus.PENDING_REVIEW);
    }

    @Test
    void shouldApproveOrganisation() {
        when(organisationRepository.findById(any())).thenReturn(Optional.of(pendingOrg));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Organisation result = service.approveOrganisation(pendingOrg.getId(), makeAdmin(adminUser));

        assertThat(result.getStatus()).isEqualTo(OrganisationStatus.APPROVED);
        verify(auditLogRepository).save(any());
    }

    @Test
    void shouldRejectOrganisation() {
        when(organisationRepository.findById(any())).thenReturn(Optional.of(pendingOrg));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Organisation result = service.rejectOrganisation(pendingOrg.getId(), makeAdmin(adminUser), "Incomplete info");

        assertThat(result.getStatus()).isEqualTo(OrganisationStatus.REJECTED);
        verify(auditLogRepository).save(any());
    }

    @Test
    void shouldDenyNonAdminFromApproving() {
        assertThatThrownBy(() -> service.approveOrganisation(UUID.randomUUID(), nonAdminUser))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldNotApproveOrganisationNotInPendingReview() {
        Organisation approvedOrg = buildOrg(OrganisationStatus.APPROVED);
        when(organisationRepository.findById(any())).thenReturn(Optional.of(approvedOrg));

        assertThatThrownBy(() -> service.approveOrganisation(approvedOrg.getId(), makeAdmin(adminUser)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldSuspendApprovedOrganisation() {
        Organisation approvedOrg = buildOrg(OrganisationStatus.APPROVED);
        when(organisationRepository.findById(any())).thenReturn(Optional.of(approvedOrg));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Organisation result = service.suspendOrganisation(approvedOrg.getId(), makeAdmin(adminUser), "Policy violation");

        assertThat(result.getStatus()).isEqualTo(OrganisationStatus.SUSPENDED);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Organisation buildOrg(OrganisationStatus status) {
        Organisation org = new Organisation("Test Org", null, PlatformRole.SERVICE_PROVIDER,
                "org@test.com", null, null, null, "Cape Town", "South Africa");
        org.transitionTo(status);
        return org;
    }

    /** Creates an admin User using a subclass that overrides isAdmin(). */
    private User makeAdmin(User base) {
        return new User(base.getCognitoSubject(), base.getEmail(), base.getDisplayName()) {
            @Override
            public boolean isAdmin() { return true; }
        };
    }
}
