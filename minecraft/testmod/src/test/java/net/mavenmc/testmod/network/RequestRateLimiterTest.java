package net.mavenmc.testmod.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestRateLimiterTest {
    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    void firstRequestIsAllowed() {
        assertTrue(new RequestRateLimiter(20).tryAcquire(alice, 100));
    }

    @Test
    void secondRequestWithinIntervalIsRejected() {
        RequestRateLimiter limiter = new RequestRateLimiter(20);
        limiter.tryAcquire(alice, 100);

        assertFalse(limiter.tryAcquire(alice, 119));
        assertTrue(limiter.tryAcquire(alice, 120));
    }

    @Test
    void playersAreLimitedIndependently() {
        RequestRateLimiter limiter = new RequestRateLimiter(20);
        limiter.tryAcquire(alice, 100);

        assertTrue(limiter.tryAcquire(bob, 101));
    }

    @Test
    void forgetRemovesPlayerState() {
        RequestRateLimiter limiter = new RequestRateLimiter(20);
        limiter.tryAcquire(alice, 100);
        limiter.forget(alice);

        assertEquals(0, limiter.trackedPlayers());
        assertTrue(limiter.tryAcquire(alice, 101));
    }

    @Test
    void invalidIntervalIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RequestRateLimiter(0));
    }
}
