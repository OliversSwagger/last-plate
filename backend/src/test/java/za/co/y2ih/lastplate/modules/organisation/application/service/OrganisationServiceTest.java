package za.co.y2ih.lastplate.modules.organisation.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationAlreadyExistsException;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationNotFoundException;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationMember;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationMemberRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationVerificationRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.RegisterOrganisationRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.SubmitVerificationRequest;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganisationServiceTest {

    @Mock
    private OrganisationRepository organisationRepository;
    @Mock
    private OrganisationMemberRepository memberRepository;
    @Mock
    private OrganisationVerificationRepository verificationRepository;

    @InjectMocks
    private OrganisationService service;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User("cognito-sub-123", "user@example.com", "Test User");
    }

    @Test
    void shouldRegisterOrganisationWhenUserHasNoExistingOrganisation() {
        when(memberRepository.existsByUserId(any())).thenReturn(false);
        when(organisationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Organisation result = service.registerOrganisation(testUser, buildRegisterRequest());

        assertThat(result.getName()).isEqualTo("Test Org");
        assertThat(result.getPlatformRole()).isEqualTo(PlatformRole.SERVICE_PROVIDER);
        assertThat(result.getStatus()).isEqualTo(OrganisationStatus.PENDING_VERIFICATION);
        verify(organisationRepository).save(any(Organisation.class));
        verify(memberRepository).save(any(OrganisationMember.class));
    }

    @Test
    void shouldThrowWhenUserAlreadyHasOrganisation() {
        when(memberRepository.existsByUserId(any())).thenReturn(true);

        assertThatThrownBy(() -> service.registerOrganisation(testUser, buildRegisterRequest()))
                .isInstanceOf(OrganisationAlreadyExistsException.class);
    }

    @Test
    void shouldThrowWhenUserHasNoOrganisation() {
        when(memberRepository.findByUserId(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMyOrganisation(testUser))
                .isInstanceOf(OrganisationNotFoundException.class);
    }

    @Test
    void shouldTransitionToPendingReviewWhenVerificationSubmitted() {
        Organisation org = new Organisation("Org", null, PlatformRole.SERVICE_PROVIDER,
                "org@test.com", null, null, null, "Cape Town", "South Africa");
        OrganisationMember member = new OrganisationMember(testUser, org, "OWNER");
        when(memberRepository.findByUserId(any())).thenReturn(Optional.of(member));
        when(verificationRepository.findByOrganisationId(any())).thenReturn(Optional.empty());
        when(verificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SubmitVerificationRequest req = new SubmitVerificationRequest();
        req.setPrimaryContactName("Jane Smith");
        req.setActivitiesDescription("We feed 200 people daily");

        Organisation result = service.submitVerification(testUser, req);

        assertThat(result.getStatus()).isEqualTo(OrganisationStatus.PENDING_REVIEW);
    }

    @Test
    void shouldNotAllowVerificationSubmissionFromPendingReviewStatus() {
        Organisation org = new Organisation("Org", null, PlatformRole.SERVICE_PROVIDER,
                "org@test.com", null, null, null, "Cape Town", "South Africa");
        org.transitionTo(OrganisationStatus.PENDING_REVIEW);
        OrganisationMember member = new OrganisationMember(testUser, org, "OWNER");
        when(memberRepository.findByUserId(any())).thenReturn(Optional.of(member));

        SubmitVerificationRequest req = new SubmitVerificationRequest();
        req.setPrimaryContactName("Jane");
        req.setActivitiesDescription("desc");

        assertThatThrownBy(() -> service.submitVerification(testUser, req))
                .isInstanceOf(IllegalStateException.class);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private RegisterOrganisationRequest buildRegisterRequest() {
        RegisterOrganisationRequest req = new RegisterOrganisationRequest();
        req.setName("Test Org");
        req.setPlatformRole(PlatformRole.SERVICE_PROVIDER);
        req.setContactEmail("contact@testorg.com");
        req.setCity("Cape Town");
        req.setCountry("South Africa");
        return req;
    }
}
