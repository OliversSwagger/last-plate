package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CognitoUserInfoClientTest {

    private static final String USER_INFO_URI = "https://auth.example.test/oauth2/userInfo";

    private MockRestServiceServer server;
    private CognitoUserInfoClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new CognitoUserInfoClient(builder, USER_INFO_URI);
    }

    @Test
    void shouldReturnEmailAndSendAccessTokenAsBearer() {
        server.expect(requestTo(USER_INFO_URI))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer token-123"))
                .andRespond(withSuccess("{\"sub\":\"s-1\",\"email\":\"person@example.com\"}",
                        MediaType.APPLICATION_JSON));

        String email = client.fetchEmail("token-123");

        assertThat(email).isEqualTo("person@example.com");
        server.verify();
    }

    @Test
    void shouldFailExplicitlyWhenResponseHasNoEmail() {
        server.expect(requestTo(USER_INFO_URI))
                .andRespond(withSuccess("{\"sub\":\"s-1\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.fetchEmail("token-123"))
                .isInstanceOf(EmailNotAvailableException.class);
    }

    @Test
    void shouldFailExplicitlyWhenEmailIsBlank() {
        server.expect(requestTo(USER_INFO_URI))
                .andRespond(withSuccess("{\"sub\":\"s-1\",\"email\":\"   \"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.fetchEmail("token-123"))
                .isInstanceOf(EmailNotAvailableException.class);
    }

    @Test
    void shouldReportUnavailableWhenCognitoReturnsServerError() {
        server.expect(requestTo(USER_INFO_URI)).andRespond(withServerError());

        assertThatThrownBy(() -> client.fetchEmail("token-123"))
                .isInstanceOf(UserInfoUnavailableException.class);
    }

    @Test
    void shouldReportUnavailableWhenCognitoRejectsTheToken() {
        server.expect(requestTo(USER_INFO_URI))
                .andRespond(withStatus(org.springframework.http.HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> client.fetchEmail("token-123"))
                .isInstanceOf(UserInfoUnavailableException.class);
    }

    @Test
    void shouldReportUnavailableOnNetworkFailureWithoutLeakingTheToken() {
        server.expect(requestTo(USER_INFO_URI))
                .andRespond(withException(new IOException("connection reset")));

        assertThatThrownBy(() -> client.fetchEmail("secret-token-value"))
                .isInstanceOf(UserInfoUnavailableException.class)
                .hasMessageNotContaining("secret-token-value");
    }
}
