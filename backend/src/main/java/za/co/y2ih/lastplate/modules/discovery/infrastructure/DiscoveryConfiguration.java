package za.co.y2ih.lastplate.modules.discovery.infrastructure;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers the {@code discovery.*} settings. */
@Configuration
@EnableConfigurationProperties(DiscoveryProperties.class)
public class DiscoveryConfiguration {
}
