package za.co.y2ih.lastplate.modules.reporting.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;
import za.co.y2ih.lastplate.modules.handover.infrastructure.persistence.HandoverRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.modules.reporting.infrastructure.web.dto.ImpactReportResponse;
import za.co.y2ih.lastplate.modules.reporting.infrastructure.web.dto.ImpactReportResponse.UnitQuantity;

import java.time.Instant;
import java.util.List;

/**
 * Read-only aggregation across modules. It only counts and sums recorded data;
 * it never modifies another module's tables.
 */
@Service
public class ImpactReportService {

    private static final List<RequestStatus> APPROVED_STATUSES =
            List.of(RequestStatus.APPROVED, RequestStatus.COMPLETED);
    private static final List<HandoverStatus> FINISHED_HANDOVERS =
            List.of(HandoverStatus.COMPLETED, HandoverStatus.DISCREPANCY);

    private final FoodListingRepository listingRepository;
    private final DonationRequestRepository requestRepository;
    private final HandoverRepository handoverRepository;
    private final OrganisationRepository organisationRepository;

    public ImpactReportService(FoodListingRepository listingRepository,
                               DonationRequestRepository requestRepository,
                               HandoverRepository handoverRepository,
                               OrganisationRepository organisationRepository) {
        this.listingRepository = listingRepository;
        this.requestRepository = requestRepository;
        this.handoverRepository = handoverRepository;
        this.organisationRepository = organisationRepository;
    }

    @Transactional(readOnly = true)
    public ImpactReportResponse generate() {
        List<UnitQuantity> quantities = handoverRepository.sumReceivedByUnit(FINISHED_HANDOVERS).stream()
                .map(row -> new UnitQuantity((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        return new ImpactReportResponse(
                listingRepository.count(),
                requestRepository.count(),
                requestRepository.countByStatusIn(APPROVED_STATUSES),
                handoverRepository.countByStatusIn(FINISHED_HANDOVERS),
                handoverRepository.countByStatusIn(List.of(HandoverStatus.DISCREPANCY)),
                organisationRepository.countByPlatformRoleAndStatus(
                        PlatformRole.SERVICE_PROVIDER, OrganisationStatus.APPROVED),
                organisationRepository.countByPlatformRoleAndStatus(
                        PlatformRole.SERVICE_CONSUMER, OrganisationStatus.APPROVED),
                quantities,
                Instant.now());
    }
}
