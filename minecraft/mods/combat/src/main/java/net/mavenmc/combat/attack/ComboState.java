package net.mavenmc.combat.attack;

/**
 * Combo progress of one attacker (pure logic, used on server and client). An attack may start when the previous one
 * is (almost) over; within the combo window the next attack of the combo follows, otherwise the combo restarts.
 */
public final class ComboState {
    /** A tap this many ticks before the current attack ends is accepted (feels responsive, needs no exact timing). */
    public static final int BUFFER_TICKS = 3;
    /** Longer than any attack: a stored start further in the future belongs to another world's clock. */
    private static final int MAX_AHEAD_TICKS = 200;

    private int index = -1;
    private long start = Long.MIN_VALUE / 2;
    private int length;
    private int hitTick;
    private boolean hitDone = true;

    /**
     * Which combo attack a tap at {@code now} starts, or -1 if the current attack is not far enough.
     *
     * @param comboSize   attacks in the combo
     * @param comboWindow ticks after an attack in which the combo continues
     */
    public int next(long now, int comboSize, int comboWindow) {
        clampToClock(now);
        long end = start + length;
        if (now < end - BUFFER_TICKS) {
            return -1;
        }
        if (index >= 0 && now <= end + comboWindow) {
            return (index + 1) % comboSize;
        }
        return 0;
    }

    /** Starts attack {@code index}, which lasts {@code length} ticks and hits at {@code hitTick}. */
    public void start(int index, long now, int length, int hitTick) {
        clampToClock(now);
        this.index = index;
        // A buffered tap starts right after the current attack, not in the middle of it.
        this.start = Math.max(now, start + this.length);
        this.length = length;
        this.hitTick = hitTick;
        this.hitDone = false;
    }

    /** Whether the hit of the current attack is due at {@code now} and has not happened yet; marks it as done. */
    public boolean takeHit(long now) {
        if (!hitDone && now >= start + hitTick) {
            hitDone = true;
            return true;
        }
        return false;
    }

    public boolean isAttacking(long now) {
        clampToClock(now);
        return now < start + length;
    }

    /**
     * The game time of another world (or a restarted server) can be much smaller than the stored start: then the
     * stored attack belongs to the old world and is forgotten. Without this, attacks and walking stayed blocked after
     * switching to a newer world until its clock caught up.
     */
    private void clampToClock(long now) {
        // A buffered attack starts in the future, but never further than one attack ahead.
        if (start - now > MAX_AHEAD_TICKS) {
            reset();
        }
    }

    public int index() {
        return index;
    }

    public long start() {
        return start;
    }

    public void reset() {
        index = -1;
        start = Long.MIN_VALUE / 2;
        hitDone = true;
        length = 0;
    }
}
