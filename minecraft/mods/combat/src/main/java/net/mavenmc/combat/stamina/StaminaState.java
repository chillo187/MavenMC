package net.mavenmc.combat.stamina;

/**
 * Stamina of one player (pure logic, unit-tested): the stamina wheel. A full wheel holds {@link #WHEEL} points; the
 * player starts with a part of it (config) and bonuses (attributes) extend it. It refills at a steady pace whenever
 * no stamina was spent for a moment; attacks and holding the guard do not stop it. When it runs empty the player is
 * exhausted (wheel red, nothing that costs stamina works) until a quarter of the own wheel is back.
 */
public final class StaminaState {
    /** Points of a full wheel. */
    public static final float WHEEL = 100.0F;
    /** Ticks after spending stamina before it refills (1 second). */
    public static final int REGEN_DELAY_TICKS = 20;
    /** Points per tick at 100 % regeneration (5 per second). */
    public static final float REGEN_PER_TICK = 5.0F / 20.0F;
    /** Part of the own wheel that must be back before an exhausted player can act again. */
    public static final float RECOVER_RATIO = 0.25F;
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

    /** The wheel ran empty and is not yet a quarter full again. */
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
        if (exhausted && stamina >= max * RECOVER_RATIO) {
            exhausted = false;
        }
    }

    /**
     * Heavy armor makes stamina costs higher: player weight 40, each armor point 2.5.
     *
     * @param armor   the player's armor points
     * @param penalty how strongly the weight counts, 0..1
     */
    public static float costFactor(double armor, float penalty) {
        float weight = 40.0F + (float) armor * 2.5F;
        return (weight / 40.0F - 1.0F) * penalty + 1.0F;
    }
}
