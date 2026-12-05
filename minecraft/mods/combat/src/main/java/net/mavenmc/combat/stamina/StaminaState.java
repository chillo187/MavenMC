package net.mavenmc.combat.stamina;

/**
 * Stamina of one player (pure logic, unit-tested), as in Epic Fight's {@code PlayerPatch}: actions (attacks, rolls,
 * guarding) pause the regeneration for 30 ticks; then it regenerates, faster when much is left.
 */
public final class StaminaState {
    /** Epic Fight: ticks after an action before the stamina regenerates. */
    public static final int REGEN_AWAIT_TICKS = 30;

    private float stamina;
    private int awaitTicks;

    public StaminaState(float stamina) {
        this.stamina = stamina;
    }

    public float stamina() {
        return stamina;
    }

    public void set(float value, float max) {
        stamina = Math.clamp(value, 0.0F, max);
    }

    /** An action happened: the regeneration waits again. */
    public void action() {
        awaitTicks = REGEN_AWAIT_TICKS;
    }

    /** Takes stamina if enough is there; an action either way when taken. */
    public boolean tryConsume(float amount) {
        if (stamina < amount) {
            return false;
        }
        stamina -= amount;
        action();
        return true;
    }

    /**
     * One tick (Epic Fight's formula).
     *
     * @param regen    regeneration factor (1 = Epic Fight)
     * @param inAction the player is in an action (attack): the wait does not count down
     */
    public void tick(float max, float regen, boolean inAction) {
        if (!inAction && awaitTicks > 0) {
            awaitTicks--;
        }
        if (regen > 0.0F) {
            // Epic Fight: 30 - 900 / (30 * regen); a higher regeneration starts earlier. Never later than the wait.
            int regenWhenLessThan = Math.max(0, 30 - 900 / Math.max(1, (int) (30 * regen)));
            if (stamina < max && awaitTicks <= regenWhenLessThan) {
                float ratio = stamina / (max - stamina * 0.5F);
                float factor = 1.0F + ratio * ratio;
                stamina = Math.min(max, stamina + max * 0.01F * factor * regen);
            }
        }
        if (stamina > max) {
            stamina = max;
        }
    }

    /**
     * Epic Fight's weight penalty: costs grow with the weight of the armor (player 40, each armor point 2.5).
     *
     * @param armor   the player's armor points
     * @param penalty how strongly the weight counts, 0..1 (Epic Fight: 1)
     */
    public static float costFactor(double armor, float penalty) {
        float weight = 40.0F + (float) armor * 2.5F;
        return (weight / 40.0F - 1.0F) * penalty + 1.0F;
    }
}
