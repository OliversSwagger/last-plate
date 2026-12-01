package za.co.y2ih.lastplate.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

// Personal Changes for Local Development
import org.springframework.context.annotation.Profile;

/**
 * Spring Security configuration for Last Plate.
 *
 * <p>Uses lambda DSL exclusively (method-chaining DSL was removed in Spring Security 7).
 * Session management is stateless – all authentication is via JWT.
 * JWT tokens are issued and signed by Amazon Cognito.</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    private final CorsConfigurationSource corsConfigurationSource;
    private final UserRepository userRepository;
    private final AuthenticatedUserContext userContext;
    private final UserInfoProvider userInfoProvider;

    public SecurityConfiguration(
            CorsConfigurationSource corsConfigurationSource,
            UserRepository userRepository,
            AuthenticatedUserContext userContext,
            UserInfoProvider userInfoProvider) {
        this.corsConfigurationSource = corsConfigurationSource;
        this.userRepository = userRepository;
        this.userContext = userContext;
        this.userInfoProvider = userInfoProvider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Deliberately NOT a Spring bean: a Filter bean would also be registered by Spring Boot
        // in the servlet chain, and OncePerRequestFilter would then skip the run that matters.
        UserResolutionFilter userResolutionFilter =
                new UserResolutionFilter(userRepository, userContext, userInfoProvider);

        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/health").permitAll()
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> {})
            )
            // Must run AFTER the bearer token has been validated so the Jwt principal exists.
            .addFilterAfter(userResolutionFilter, BearerTokenAuthenticationFilter.class);

        return http.build();
    }
}
