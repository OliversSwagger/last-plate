package za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.discovery.application.service.AddressMatch;

import java.util.List;

/**
 * Candidates for the user to choose from. The coordinates go only to the user who typed the
 * address (a provider's own collection point, or a consumer's own search origin).
 */
public record AddressSearchResponse(List<Candidate> candidates) {

    public record Candidate(
            String label,
            double latitude,
            double longitude,
            Double matchScore,
            String placeType,
            String locality,
            String postalCode,
            boolean lowConfidence) {
    }

    public static AddressSearchResponse from(List<AddressMatch> matches) {
        return new AddressSearchResponse(matches.stream()
                .map(m -> new Candidate(
                        m.candidate().label(),
                        m.candidate().latitude(),
                        m.candidate().longitude(),
                        m.candidate().matchScore(),
                        m.candidate().placeType(),
                        m.candidate().locality(),
                        m.candidate().postalCode(),
                        m.lowConfidence()))
                .toList());
    }
}
