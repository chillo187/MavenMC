package net.mavenmc.combat.attack;

/**
 * Combo progress of one attacker (pure logic, used on server and client). An attack may start when the previous one
 * is (almost) over; within the combo window the next attack of the combo follows, otherwise the combo restarts.
 */
public final class ComboState {
    /** A tap this many ticks before the current attack ends is accepted (feels responsive, needs no exact timing). */
    public static final int BUFFER_TICKS = 3;
    /**
     * Extra buffer on the server: the client accepted the tap with {@link #BUFFER_TICKS}, but its attack started a
     * tick or two earlier than the server's (the click packet arrives later), so the same tap is "too early" for the
     * server now and then. Only taps the client accepted reach the server, so this cannot start extra attacks.
     */
    public static final int SERVER_EXTRA_TICKS = 5;
    /** Longer than any attack: a stored start further in the future belongs to another world's clock. */
    private static final int MAX_AHEAD_TICKS = 200;

    private final int buffer;
    private int index = -1;
    private long start = Long.MIN_VALUE / 2;
    private int length;

    /** Combo state with the client's buffer. */
    public ComboState() {
        this(BUFFER_TICKS);
    }

    /** @param buffer ticks before the end of an attack from which a tap is accepted */
    public ComboState(int buffer) {
        this.buffer = buffer;
    }

    /**
     * Which combo attack a tap at {@code now} starts, or -1 if the current attack is not far enough.
     *
     * @param comboSize   attacks in the combo
     * @param comboWindow ticks after an attack in which the combo continues
     */
    public int next(long now, int comboSize, int comboWindow) {
        clampToClock(now);
        long end = start + length;
        if (now < end - buffer) {
            return -1;
        }
        if (index >= 0 && now <= end + comboWindow) {
            return (index + 1) % comboSize;
        }
        return 0;
    }

    /** Starts combo attack {@code index}, which lasts {@code length} ticks. */
    public void start(int index, long now, int length) {
        clampToClock(now);
        this.index = index;
        begin(now, length);
    }

    /**
     * Starts an attack outside the combo (dash or air attack): the combo position stays, so the next tap
     * continues where the combo was.
     */
    public void startSpecial(long now, int length) {
        clampToClock(now);
        begin(now, length);
    }

    private void begin(long now, int length) {
        // A buffered tap starts right after the current attack, not in the middle of it.
        this.start = Math.max(now, start + this.length);
        this.length = length;
    }

    /** Whether a new attack may be started at {@code now} (the current one is over or nearly over). */
    public boolean ready(long now) {
        clampToClock(now);
        return now >= start + length - buffer;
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

    public int length() {
        return length;
    }

    public void reset() {
        index = -1;
        start = Long.MIN_VALUE / 2;
        length = 0;
    }
}
