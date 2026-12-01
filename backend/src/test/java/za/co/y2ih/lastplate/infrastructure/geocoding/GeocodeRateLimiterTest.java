package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Spec 04 tests G-07 and G-07a. */
class GeocodeRateLimiterTest {

    /** A clock the test can move forward. */
    private static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T10:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void shouldRefuseTheRequestAfterTheLimitWithinTheWindow() {
        // G-07
        MutableClock clock = new MutableClock();
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(20, Duration.ofMinutes(1), clock);
        UUID user = UUID.randomUUID();

        for (int i = 1; i <= 20; i++) {
            assertThat(limiter.tryAcquire(user)).as("request %d", i).isTrue();
        }

        assertThat(limiter.tryAcquire(user)).as("request 21").isFalse();
    }

    @Test
    void shouldNotAffectAnotherUser() {
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(2, Duration.ofMinutes(1), new MutableClock());
        UUID busy = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        limiter.tryAcquire(busy);
        limiter.tryAcquire(busy);

        assertThat(limiter.tryAcquire(busy)).isFalse();
        assertThat(limiter.tryAcquire(other)).isTrue();
    }

    @Test
    void shouldAllowRequestsAgainWhenTheWindowHasPassed() {
        MutableClock clock = new MutableClock();
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(2, Duration.ofMinutes(1), clock);
        UUID user = UUID.randomUUID();
        limiter.tryAcquire(user);
        limiter.tryAcquire(user);
        assertThat(limiter.tryAcquire(user)).isFalse();

        clock.advance(Duration.ofSeconds(61));

        assertThat(limiter.tryAcquire(user)).isTrue();
    }

    @Test
    void shouldUseASlidingWindowRatherThanAFixedOne() {
        MutableClock clock = new MutableClock();
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(2, Duration.ofMinutes(1), clock);
        UUID user = UUID.randomUUID();
        limiter.tryAcquire(user);              // t = 0
        clock.advance(Duration.ofSeconds(40));
        limiter.tryAcquire(user);              // t = 40
        clock.advance(Duration.ofSeconds(25)); // t = 65: the first request has expired, the second has not

        assertThat(limiter.tryAcquire(user)).isTrue();
        assertThat(limiter.tryAcquire(user)).isFalse();
    }

    @Test
    void shouldEvictUsersWhoseRequestsAreAllOutsideTheWindow() {
        // G-07a
        MutableClock clock = new MutableClock();
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(5, Duration.ofMinutes(1), clock);
        limiter.tryAcquire(UUID.randomUUID());
        limiter.tryAcquire(UUID.randomUUID());
        assertThat(limiter.trackedUsers()).isEqualTo(2);

        clock.advance(Duration.ofMinutes(2));
        limiter.evictIdle();

        assertThat(limiter.trackedUsers()).isZero();
    }

    @Test
    void shouldEvictIdleUsersAutomaticallyAsTrafficContinues() {
        MutableClock clock = new MutableClock();
        GeocodeRateLimiter limiter = new GeocodeRateLimiter(1000, Duration.ofMinutes(1), clock);
        for (int i = 0; i < 50; i++) {
            limiter.tryAcquire(UUID.randomUUID());
        }
        clock.advance(Duration.ofMinutes(2));

        // 100 further calls from one user triggers at least one automatic sweep
        UUID active = UUID.randomUUID();
        for (int i = 0; i < 100; i++) {
            limiter.tryAcquire(active);
        }

        assertThat(limiter.trackedUsers()).isEqualTo(1);
    }

    @Test
    void shouldRejectAnInvalidLimit() {
        assertThatThrownBy(() -> new GeocodeRateLimiter(0, Duration.ofMinutes(1), Clock.systemUTC()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
