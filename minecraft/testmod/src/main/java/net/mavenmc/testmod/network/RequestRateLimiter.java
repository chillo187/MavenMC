package net.mavenmc.testmod.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Allows at most one request per player within a minimum number of server ticks.
 * Only used on the server thread, therefore not synchronized.
 */
public final class RequestRateLimiter {
    private final long minIntervalTicks;
    private final Map<UUID, Long> lastAcceptedTick = new HashMap<>();

    public RequestRateLimiter(long minIntervalTicks) {
        if (minIntervalTicks < 1) {
            throw new IllegalArgumentException("minIntervalTicks must be >= 1");
        }
        this.minIntervalTicks = minIntervalTicks;
    }

    /** Returns {@code true} and records the request if the player may send a request at {@code currentTick}. */
    public boolean tryAcquire(UUID player, long currentTick) {
        Long last = lastAcceptedTick.get(player);
        if (last != null && currentTick - last < minIntervalTicks) {
            return false;
        }
        lastAcceptedTick.put(player, currentTick);
        return true;
    }

    /** Removes stored state of a player (call on disconnect to avoid leaks). */
    public void forget(UUID player) {
        lastAcceptedTick.remove(player);
    }

    int trackedPlayers() {
        return lastAcceptedTick.size();
    }
}
