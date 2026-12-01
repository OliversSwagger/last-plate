package za.co.y2ih.lastplate.infrastructure.geocoding;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Sliding-window limit on geocode requests per user.
 *
 * <p><b>Limitations (single-instance MVP):</b> the counters live in this JVM, so a restart resets
 * them, and several backend instances would each count separately (the effective limit multiplies
 * by the instance count). It does not stop one person using several accounts. Idle users are
 * evicted so memory stays bounded.</p>
 */
public class GeocodeRateLimiter {

    private static final int EVICT_EVERY_N_CALLS = 100;

    private final int maxRequests;
    private final Duration window;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Deque<Instant>> requestTimes = new ConcurrentHashMap<>();
    private final AtomicInteger calls = new AtomicInteger();

    public GeocodeRateLimiter(int maxRequests, Duration window, Clock clock) {
        if (maxRequests < 1) {
            throw new IllegalArgumentException("maxRequests must be at least 1");
        }
        this.maxRequests = maxRequests;
        this.window = window;
        this.clock = clock;
    }

    /** Records a request for the user when they are within the limit. Returns false when over the limit. */
    public boolean tryAcquire(UUID userId) {
        Instant now = clock.instant();
        Instant cutoff = now.minus(window);
        boolean[] allowed = {false};

        requestTimes.compute(userId, (id, times) -> {
            Deque<Instant> recent = times != null ? times : new ArrayDeque<>();
            dropExpired(recent, cutoff);
            if (recent.size() < maxRequests) {
                recent.addLast(now);
                allowed[0] = true;
            }
            return recent;
        });

        if (calls.incrementAndGet() % EVICT_EVERY_N_CALLS == 0) {
            evictIdle();
        }
        return allowed[0];
    }

    /** Removes users with no request inside the window. */
    public void evictIdle() {
        Instant cutoff = clock.instant().minus(window);
        for (UUID userId : requestTimes.keySet()) {
            requestTimes.computeIfPresent(userId, (id, times) -> {
                dropExpired(times, cutoff);
                return times.isEmpty() ? null : times;
            });
        }
    }

    /** Number of users currently tracked (for tests and monitoring). */
    public int trackedUsers() {
        return requestTimes.size();
    }

    private static void dropExpired(Deque<Instant> times, Instant cutoff) {
        while (!times.isEmpty() && !times.peekFirst().isAfter(cutoff)) {
            times.pollFirst();
        }
    }
}
