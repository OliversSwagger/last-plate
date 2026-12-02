package za.co.y2ih.lastplate.infrastructure.security;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.util.Set;

/**
 * Local development security configuration. <b>Active only under the {@code local} profile</b>;
 * {@link SecurityConfiguration} is the production chain and is inactive under {@code local}, so
 * exactly one security chain exists in every profile.
 *
 * <p>There is no Cognito here. Instead {@link LocalDevUserFilter} turns the {@code X-Dev-User-Email}
 * header into the current user, which lets the whole application be used on a developer machine.
 * That means <b>anyone who can reach the server can impersonate any user</b>. To limit the exposure
 * the backend must listen only on the loopback address under this profile; start-up fails if it
 * does not.</p>
 */
@Configuration
@EnableWebSecurity
@Profile("local")
public class LocalSecurityConfiguration {

    private static final Logger log = LoggerFactory.getLogger(LocalSecurityConfiguration.class);

    private static final Set<String> LOOPBACK_ADDRESSES = Set.of("127.0.0.1", "localhost", "::1");

    private final CorsConfigurationSource corsConfigurationSource;
    private final UserRepository userRepository;
    private final AuthenticatedUserContext userContext;
    private final String serverAddress;

    public LocalSecurityConfiguration(
            CorsConfigurationSource corsConfigurationSource,
            UserRepository userRepository,
            AuthenticatedUserContext userContext,
            @Value("${server.address:}") String serverAddress) {
        this.corsConfigurationSource = corsConfigurationSource;
        this.userRepository = userRepository;
        this.userContext = userContext;
        this.serverAddress = serverAddress;
    }

    @PostConstruct
    void checkLocalOnlySafeguards() {
        requireLoopbackAddress(serverAddress);
        log.warn("""

                ================================================================================
                LOCAL DEVELOPMENT AUTHENTICATION IS ACTIVE (profile 'local').
                Cognito is NOT used. Any request that sends the {} header is treated as
                that user, so anyone who can reach this server can impersonate ANY user,
                including administrators. Never use the 'local' profile on a shared, public or
                deployed system. The server is bound to {} only.
                ================================================================================""",
                LocalDevUserFilter.HEADER, serverAddress);
    }

    /** Fails start-up unless the server listens on the loopback interface only. */
    static void requireLoopbackAddress(String address) {
        if (address == null || !LOOPBACK_ADDRESSES.contains(address.trim())) {
            throw new IllegalStateException("The 'local' profile permits user impersonation, so "
                    + "server.address must be 127.0.0.1 (or localhost or ::1), but it is '"
                    + (address == null || address.isBlank() ? "not set" : address)
                    + "'. Remove any SERVER_ADDRESS override or run without the 'local' profile.");
        }
    }

    @Bean
    public SecurityFilterChain localSecurityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().permitAll()
                )
                // Deliberately NOT a Spring bean (same reason as UserResolutionFilter): this is the
                // only place the filter is created, so it cannot run under any other profile.
                .addFilterBefore(new LocalDevUserFilter(userRepository, userContext), AuthorizationFilter.class);

        return http.build();
    }
}
