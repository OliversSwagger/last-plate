package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserResolutionFilterTest {

    private static final String SUBJECT = "sub-1";
    private static final String TOKEN = "access-token";

    @Mock private UserRepository userRepository;
    @Mock private AuthenticatedUserContext userContext;
    @Mock private UserInfoProvider userInfoProvider;

    private UserResolutionFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new UserResolutionFilter(userRepository, userContext, userInfoProvider);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldLoadKnownUserFromDatabaseWithoutCallingUserInfo() throws Exception {
        authenticate();
        User existing = new User(SUBJECT, "known@example.com", "known@example.com");
        when(userRepository.findByCognitoSubject(SUBJECT)).thenReturn(Optional.of(existing));

        filter.doFilter(request, response, chain);

        verify(userContext).setUser(existing);
        verifyNoInteractions(userInfoProvider);
        verify(userRepository, never()).save(any());
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldFetchEmailAndPersistNewUserOnFirstSignIn() throws Exception {
        authenticate();
        when(userRepository.findByCognitoSubject(SUBJECT)).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail(TOKEN)).thenReturn("new@example.com");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        filter.doFilter(request, response, chain);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getCognitoSubject()).isEqualTo(SUBJECT);
        assertThat(saved.getValue().getEmail()).isEqualTo("new@example.com");
        verify(userContext).setUser(saved.getValue());
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldRejectWithForbiddenAndNotCreateUserWhenEmailIsMissing() throws Exception {
        authenticate();
        when(userRepository.findByCognitoSubject(SUBJECT)).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail(TOKEN)).thenThrow(new EmailNotAvailableException());

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("EMAIL_REQUIRED");
        verify(userRepository, never()).save(any());
        verify(userContext, never()).setUser(any());
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void shouldRejectWithServiceUnavailableAndNotCreateUserWhenUserInfoFails() throws Exception {
        authenticate();
        when(userRepository.findByCognitoSubject(SUBJECT)).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail(TOKEN))
                .thenThrow(new UserInfoUnavailableException("down", new RuntimeException()));

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).contains("USER_INFO_UNAVAILABLE");
        verify(userRepository, never()).save(any());
        verify(userContext, never()).setUser(any());
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void shouldReuseUserCreatedByAConcurrentFirstRequest() throws Exception {
        authenticate();
        User createdElsewhere = new User(SUBJECT, "new@example.com", "new@example.com");
        when(userRepository.findByCognitoSubject(SUBJECT))
                .thenReturn(Optional.empty(), Optional.of(createdElsewhere));
        when(userInfoProvider.fetchEmail(TOKEN)).thenReturn("new@example.com");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        filter.doFilter(request, response, chain);

        verify(userContext).setUser(createdElsewhere);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldRejectWithConflictWhenEmailBelongsToADifferentAccount() throws Exception {
        authenticate();
        when(userRepository.findByCognitoSubject(SUBJECT)).thenReturn(Optional.empty());
        when(userInfoProvider.fetchEmail(TOKEN)).thenReturn("taken@example.com");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("ACCOUNT_CONFLICT");
        verify(userContext, never()).setUser(any());
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void shouldPassThroughUnauthenticatedRequestsUntouched() throws Exception {
        filter.doFilter(request, response, chain);

        verifyNoInteractions(userRepository, userInfoProvider, userContext);
        verify(userInfoProvider, never()).fetchEmail(anyString());
        assertThat(chain.getRequest()).isNotNull();
    }

    private void authenticate() {
        Jwt jwt = Jwt.withTokenValue(TOKEN)
                .header("alg", "none")
                .subject(SUBJECT)
                .claim("token_use", "access")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        // The constructor that takes authorities marks the token as authenticated, as Spring
        // Security's JwtAuthenticationProvider does. The one-argument constructor does not.
        context.setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        SecurityContextHolder.setContext(context);
    }
}
