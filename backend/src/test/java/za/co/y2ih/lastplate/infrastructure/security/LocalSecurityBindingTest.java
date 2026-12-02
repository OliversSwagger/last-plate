package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The local profile must refuse to start unless the server listens on the loopback interface only. */
class LocalSecurityBindingTest {

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "localhost", "::1", " 127.0.0.1 "})
    void shouldAcceptLoopbackAddresses(String address) {
        assertThatCode(() -> LocalSecurityConfiguration.requireLoopbackAddress(address)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "0.0.0.0", "::", "192.168.1.20", "10.0.0.5", "example.com", "127.0.0.2"})
    void shouldRefuseAnyOtherAddressIncludingNoneAtAll(String address) {
        assertThatThrownBy(() -> LocalSecurityConfiguration.requireLoopbackAddress(address))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("server.address must be 127.0.0.1");
    }

    @Test
    void shouldExplainWhatToDoInTheMessage() {
        assertThatThrownBy(() -> LocalSecurityConfiguration.requireLoopbackAddress("0.0.0.0"))
                .hasMessageContaining("'0.0.0.0'")
                .hasMessageContaining("SERVER_ADDRESS");
    }
}
