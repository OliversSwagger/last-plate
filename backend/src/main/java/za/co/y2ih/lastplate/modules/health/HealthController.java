package za.co.y2ih.lastplate.modules.health;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.web.dto.HealthResponse;

import java.time.Instant;

/**
 * Public health check endpoint.
 * Returns the current status of the Last Plate API.
 * No authentication required.
 */
@RestController
@RequestMapping("${api.base-path}/health")
public class HealthController {

    @GetMapping
    public HealthResponse checkHealth() {
        return new HealthResponse(
                "UP",
                "Last Plate API",
                "1.0.0-SNAPSHOT",
                Instant.now()
        );
    }
}
