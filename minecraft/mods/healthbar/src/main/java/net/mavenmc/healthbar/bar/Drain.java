package net.mavenmc.healthbar.bar;

/**
 * The "just lost" trail behind the bar (spec H10): after a hit the old health stays visible for a moment and then
 * shrinks to the new health. Pure timing logic; one instance per entity.
 */
public final class Drain {
    /** The trail waits this long after the last hit before it shrinks. */
    public static final long HOLD_MILLIS = 400;
    /** Time the trail needs to shrink to the current health. */
    public static final long SHRINK_MILLIS = 500;

    private float lastHealth = Float.NaN;
    private float from;
    private long hitAt;

    /** Feeds the current health; returns the health the trail should show (≥ health). */
    public float update(float health, long now) {
        if (Float.isNaN(lastHealth) || health >= lastHealth) {
            if (Float.isNaN(lastHealth) || health > lastHealth) {
                from = health;
            }
            lastHealth = health;
            return shown(health, now);
        }
        // New damage: the trail starts from what it currently shows (several quick hits add up).
        from = Math.max(shown(lastHealth, now), lastHealth);
        hitAt = now;
        lastHealth = health;
        return from;
    }

    private float shown(float health, long now) {
        long since = now - hitAt;
        if (since <= HOLD_MILLIS) {
            return Math.max(from, health);
        }
        float t = Math.min(1.0F, (since - HOLD_MILLIS) / (float) SHRINK_MILLIS);
        float value = from + (health - from) * t;
        return Math.max(value, health);
    }
}
