package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import za.co.y2ih.lastplate.infrastructure.configuration.WebCorsConfiguration;
import za.co.y2ih.lastplate.modules.health.HealthController;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The local profile's security chain, exercised through MockMvc with the real
 * {@link LocalSecurityConfiguration}. A web slice is used on purpose: it needs no database, so the
 * development database settings that the {@code local} profile brings are never used.
 */
@WebMvcTest(
        controllers = HealthController.class,
        properties = "api.base-path=/api/v1"
)
@ActiveProfiles("local")
@Import({LocalSecurityConfiguration.class, WebCorsConfiguration.class})
@ImportAutoConfiguration(exclude = {
        OAuth2ResourceServerWebSecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
})
class LocalSecurityConfigurationTest {

    private static final String PROTECTED_PATH = "/api/v1/organisations/me";

    @MockitoBean private UserRepository userRepository;
    @MockitoBean private AuthenticatedUserContext authenticatedUserContext;

    @Autowired private MockMvc mockMvc;
    @Autowired private Environment environment;

    @Test
    void shouldBindTheServerToTheLoopbackAddressUnderTheLocalProfile() {
        // Also proven by the context starting at all: LocalSecurityConfiguration refuses any other address
        assertThat(environment.getProperty("server.address")).isEqualTo("127.0.0.1");
        assertThat(environment.getActiveProfiles()).contains("local");
    }

    @Test
    void shouldAnswerUnauthorizedWhenTheDevUserHeaderIsMissing() throws Exception {
        mockMvc.perform(get(PROTECTED_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("DEV_USER_REQUIRED"));

        verify(authenticatedUserContext, never()).setUser(any());
    }

    @Test
    void shouldAnswerUnauthorizedWhenTheDevUserHeaderIsNotAnEmail() throws Exception {
        mockMvc.perform(get(PROTECTED_PATH).header(LocalDevUserFilter.HEADER, "not-an-email"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldIgnoreABearerTokenBecauseCognitoIsNotUsedLocally() throws Exception {
        mockMvc.perform(get(PROTECTED_PATH).header("Authorization", "Bearer some-cognito-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldServeTheHealthEndpointWithoutAHeader() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldAnswerACorsPreflightRequestWithoutAHeader() throws Exception {
        mockMvc.perform(options(PROTECTED_PATH)
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "x-dev-user-email"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void shouldPutAnExistingUserIntoTheRequestContextAndLetTheRequestThrough() throws Exception {
        User existing = new User("real-sub", "dev.provider@example.test", "Dev Provider");
        when(userRepository.findByEmail("dev.provider@example.test")).thenReturn(Optional.of(existing));

        // No controller maps this path in the slice, so a request that gets past the filter ends as 404, not 401
        mockMvc.perform(get(PROTECTED_PATH).header(LocalDevUserFilter.HEADER, " Dev.Provider@Example.TEST "))
                .andExpect(status().isNotFound());

        verify(authenticatedUserContext).setUser(existing);
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldCreateAndUseANewUserWhenNoneExists() throws Exception {
        when(userRepository.findByEmail("new.user@example.test")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(get(PROTECTED_PATH).header(LocalDevUserFilter.HEADER, "new.user@example.test"))
                .andExpect(status().isNotFound());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getCognitoSubject()).isEqualTo("local-dev|new.user@example.test");
        verify(authenticatedUserContext).setUser(saved.getValue());
    }
}
