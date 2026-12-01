package za.co.y2ih.lastplate.modules.discovery.application.service;

import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodeCandidate;

/**
 * A geocoding candidate plus whether the user should be warned about it. The flag only drives a
 * warning in the UI; the user decides whether to confirm the candidate.
 */
public record AddressMatch(GeocodeCandidate candidate, boolean lowConfidence) {
}
