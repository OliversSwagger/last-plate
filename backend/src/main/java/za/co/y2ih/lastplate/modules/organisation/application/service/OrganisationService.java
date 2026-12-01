package za.co.y2ih.lastplate.modules.organisation.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationAlreadyExistsException;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationNotFoundException;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationMember;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationVerification;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationMemberRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationVerificationRepository;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.RegisterOrganisationRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.SubmitVerificationRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.UpdateOrganisationRequest;

import java.util.EnumSet;
import java.util.Set;

@Service
public class OrganisationService {

    private static final Logger log = LoggerFactory.getLogger(OrganisationService.class);

    private static final Set<OrganisationStatus> VERIFICATION_SUBMITTABLE_STATUSES = EnumSet.of(
            OrganisationStatus.PENDING_VERIFICATION,
            OrganisationStatus.MORE_INFO_REQUIRED
    );

    private static final Set<OrganisationStatus> UPDATABLE_STATUSES = EnumSet.of(
            OrganisationStatus.PENDING_VERIFICATION,
            OrganisationStatus.PENDING_REVIEW,
            OrganisationStatus.APPROVED,
            OrganisationStatus.MORE_INFO_REQUIRED
    );

    private final OrganisationRepository organisationRepository;
    private final OrganisationMemberRepository memberRepository;
    private final OrganisationVerificationRepository verificationRepository;

    public OrganisationService(
            OrganisationRepository organisationRepository,
            OrganisationMemberRepository memberRepository,
            OrganisationVerificationRepository verificationRepository) {
        this.organisationRepository = organisationRepository;
        this.memberRepository = memberRepository;
        this.verificationRepository = verificationRepository;
    }

    /**
     * Registers a new organisation for the given user.
     * The user becomes the first member with OWNER role.
     * Throws {@link OrganisationAlreadyExistsException} if the user already belongs to an organisation.
     */
    @Transactional
    public Organisation registerOrganisation(User user, RegisterOrganisationRequest request) {
        if (memberRepository.existsByUserId(user.getId())) {
            throw new OrganisationAlreadyExistsException();
        }

        Organisation organisation = new Organisation(
                request.getName(),
                request.getDescription(),
                request.getPlatformRole(),
                request.getContactEmail(),
                request.getContactPhone(),
                request.getAddressLine1(),
                request.getAddressLine2(),
                request.getCity(),
                request.getCountry()
        );
        organisationRepository.save(organisation);

        OrganisationMember member = new OrganisationMember(user, organisation, "OWNER");
        memberRepository.save(member);

        log.info("Organisation {} registered by user {}", organisation.getId(), user.getId());
        return organisation;
    }

    /**
     * Returns the organisation for the authenticated user.
     * Throws {@link OrganisationNotFoundException} if the user has no organisation.
     */
    @Transactional(readOnly = true)
    public Organisation getMyOrganisation(User user) {
        return memberRepository.findByUserId(user.getId())
                .map(OrganisationMember::getOrganisation)
                .orElseThrow(() -> new OrganisationNotFoundException("User has no associated organisation"));
    }

    /**
     * Updates the organisation profile. Platform role cannot be changed.
     */
    @Transactional
    public Organisation updateOrganisation(User user, UpdateOrganisationRequest request) {
        Organisation organisation = getMyOrganisation(user);

        if (!UPDATABLE_STATUSES.contains(organisation.getStatus())) {
            throw new IllegalStateException(
                    "Organisation profile cannot be updated in status: " + organisation.getStatus());
        }

        organisation.updateProfile(
                request.getName(), request.getDescription(), request.getContactEmail(),
                request.getContactPhone(), request.getAddressLine1(), request.getAddressLine2(),
                request.getCity(), request.getCountry()
        );
        log.info("Organisation {} profile updated by user {}", organisation.getId(), user.getId());
        return organisation;
    }

    /**
     * Submits verification information and transitions status to PENDING_REVIEW.
     */
    @Transactional
    public Organisation submitVerification(User user, SubmitVerificationRequest request) {
        Organisation organisation = getMyOrganisation(user);

        if (!VERIFICATION_SUBMITTABLE_STATUSES.contains(organisation.getStatus())) {
            throw new IllegalStateException(
                    "Verification cannot be submitted in status: " + organisation.getStatus());
        }

        OrganisationVerification verification = verificationRepository
                .findByOrganisationId(organisation.getId())
                .orElseGet(() -> new OrganisationVerification(
                        organisation,
                        request.getOrganisationCategory(),
                        request.getRegistrationNumber(),
                        request.getPrimaryContactName(),
                        request.getActivitiesDescription()
                ));

        // Update if already exists (re-submission after MORE_INFO_REQUIRED)
        if (verification.getId() != null) {
            verification.update(
                    request.getOrganisationCategory(),
                    request.getRegistrationNumber(),
                    request.getPrimaryContactName(),
                    request.getActivitiesDescription()
            );
        }

        verificationRepository.save(verification);
        organisation.transitionTo(OrganisationStatus.PENDING_REVIEW);

        log.info("Verification submitted for organisation {} by user {}", organisation.getId(), user.getId());
        return organisation;
    }

    @Transactional(readOnly = true)
    public OrganisationVerification getVerification(Organisation organisation) {
        return verificationRepository.findByOrganisationId(organisation.getId()).orElse(null);
    }
}
