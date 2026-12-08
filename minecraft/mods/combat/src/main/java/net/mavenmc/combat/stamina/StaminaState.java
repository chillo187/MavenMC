package net.mavenmc.combat.stamina;

/**
 * Stamina of one player (pure logic, unit-tested): the stamina wheel. A full wheel holds {@link #WHEEL} points; the
 * player starts with a part of it (config) and bonuses (attributes) extend it. It refills at a steady pace whenever
 * no stamina was spent for a moment; attacks and holding the guard do not stop it. A roll always costs
 * {@link #ROLL_COST} (one arrow), a blocked hit {@link #BLOCK_COST} – nothing makes them cheaper or dearer (owner
 * decision 2026-12-08). When it runs empty the player is exhausted (red, nothing that costs stamina works) until one
 * full arrow is back.
 */
public final class StaminaState {
    /** Points of a full wheel. */
    public static final float WHEEL = 100.0F;
    /** Ticks after spending stamina before it refills (1 second). */
    public static final int REGEN_DELAY_TICKS = 20;
    /** Points per tick at 100 % regeneration (5 per second). */
    public static final float REGEN_PER_TICK = 5.0F / 20.0F;
    /** Stamina points of a roll: one arrow, five on a full wheel. */
    public static final float ROLL_COST = 20.0F;
    /** Stamina points of a blocked hit: half an arrow. */
    public static final float BLOCK_COST = 10.0F;
    /** Below this the wheel counts as empty. */
    private static final float EMPTY = 0.05F;

    private float stamina;
    private int delayTicks;
    private boolean exhausted;

    public StaminaState(float stamina) {
        this.stamina = stamina;
    }

    public float stamina() {
        return stamina;
    }

    /** The wheel ran empty and one arrow is not yet full again. */
    public boolean exhausted() {
        return exhausted;
    }

    public void set(float value, float max) {
        stamina = Math.clamp(value, 0.0F, max);
        exhausted = false;
    }

    /**
     * Takes stamina for an action if enough is there and the player is not exhausted (owner decision 2026-12-07: an
     * action needs its full cost). Taking the last of it exhausts the player. The refill waits after every attempt.
     */
    public boolean tryConsume(float amount) {
        delayTicks = REGEN_DELAY_TICKS;
        if (exhausted || stamina < amount - EMPTY) {
            return false;
        }
        stamina -= amount;
        if (stamina < EMPTY) {
            stamina = 0.0F;
            exhausted = true;
        }
        return true;
    }

    /**
     * One tick: refills after the delay and keeps the stamina within the (possibly changed) maximum.
     *
     * @param max   the player's wheel (config base plus bonus)
     * @param regen regeneration factor (1 = 5 points per second)
     */
    public void tick(float max, float regen) {
        if (delayTicks > 0) {
            delayTicks--;
        } else if (stamina < max && regen > 0.0F) {
            stamina = Math.min(max, stamina + REGEN_PER_TICK * regen);
        }
        if (stamina > max) {
            stamina = max;
        }
        if (exhausted && stamina >= Math.min(ROLL_COST, max) - EMPTY) {
            exhausted = false;
        }
    }
}
