package net.mavenmc.combat.dodge;

/**
 * Roll charges of one player: used charges refill one after another. Used on the server (authoritative) and on
 * the client (copy from the server, simulated between updates for the display). Not thread-safe: one thread
 * per side.
 */
public final class DodgeCharges {
    private int charges;
    private int progress;
    private long lastRoll = Long.MIN_VALUE / 2;

    public DodgeCharges(int charges) {
        this.charges = Math.max(0, charges);
    }

    public int charges() {
        return charges;
    }

    /** Ticks the current recharge has run (0 while all charges are full). */
    public int progress() {
        return progress;
    }

    public boolean isFull(int maxCharges) {
        return charges >= maxCharges;
    }

    /**
     * Advances the recharge by one tick.
     *
     * @return {@code true} if the number of charges changed
     */
    public boolean tick(int maxCharges, int rechargeTicks) {
        if (charges > maxCharges) {
            charges = maxCharges;
            progress = 0;
            return true;
        }
        if (charges == maxCharges) {
            progress = 0;
            return false;
        }
        progress++;
        if (progress >= rechargeTicks) {
            charges++;
            progress = 0;
            return true;
        }
        return false;
    }

    /**
     * Uses one charge if one is available and the last roll is long enough ago.
     *
     * @param now game time in ticks
     */
    public boolean tryUse(long now) {
        if (charges <= 0 || now - lastRoll < DodgeMath.MIN_TICKS_BETWEEN_ROLLS) {
            return false;
        }
        charges--;
        lastRoll = now;
        return true;
    }

    /** Replaces the state with values from the server (client copy). */
    public void set(int charges, int progress) {
        this.charges = Math.max(0, charges);
        this.progress = Math.max(0, progress);
    }

    /** Fills all charges (e.g. after respawn). */
    public void refill(int maxCharges) {
        charges = maxCharges;
        progress = 0;
    }
}
