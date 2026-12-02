package za.co.y2ih.lastplate.modules.discovery.application.service;

import java.util.List;

public record DiscoveryPage(
        List<DiscoveryResult> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}
