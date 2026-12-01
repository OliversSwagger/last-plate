package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationNotFoundException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Drives real requests through the full Spring Security chain with only the JWT decoder, the
 * UserInfo call and the data access mocked. This proves the user-resolution filter runs AFTER
 * bearer-token authentication: if it ran earlier, the controller would receive a null user.
 */
@SpringBootTest
@ActiveProfiles("test")
class UserResolutionFilterOrderIntegrationTest {

    @Autowired private WebApplicationContext context;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private UserInfoProvider userInfoProvider;
    @MockitoBean private OrganisationService organisationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void shouldResolveUserAfterBearerAuthenticationAndPassItToTheController() throws Exception {
        when(jwtDecoder.decode("access-token")).thenReturn(accessToken());
        when(userRepository.findByCognitoSubject("sub-1")).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail("access-token")).thenReturn("person@example.com");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(organisationService.getMyOrganisation(any()))
                .thenThrow(new OrganisationNotFoundException("User has no associated organisation"));

        mockMvc.perform(get("/api/v1/organisations/me").header("Authorization", "Bearer access-token"))
                .andExpect(status().isNotFound());

        ArgumentCaptor<User> resolved = ArgumentCaptor.forClass(User.class);
        verify(organisationService).getMyOrganisation(resolved.capture());
        assertThat(resolved.getValue()).isNotNull();
        assertThat(resolved.getValue().getCognitoSubject()).isEqualTo("sub-1");
        assertThat(resolved.getValue().getEmail()).isEqualTo("person@example.com");
    }

    @Test
    void shouldReturnServiceUnavailableAndStopWhenUserInfoFailsOnFirstSignIn() throws Exception {
        when(jwtDecoder.decode("access-token")).thenReturn(accessToken());
        when(userRepository.findByCognitoSubject("sub-1")).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail("access-token"))
                .thenThrow(new UserInfoUnavailableException("down", new RuntimeException()));

        mockMvc.perform(get("/api/v1/organisations/me").header("Authorization", "Bearer access-token"))
                .andExpect(status().isServiceUnavailable());

        verify(userRepository, never()).save(any());
        verifyNoInteractions(organisationService);
    }

    @Test
    void shouldReturnUnauthorizedWithoutTouchingUserInfoWhenNoTokenIsSent() throws Exception {
        mockMvc.perform(get("/api/v1/organisations/me"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userInfoProvider, organisationService);
    }

    private Jwt accessToken() {
        return Jwt.withTokenValue("access-token")
                .header("alg", "none")
                .subject("sub-1")
                .claim("token_use", "access")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
