package net.mavenmc.combat.attack;

/**
 * Hit stun of the reference combat set (pure math, unit-tested). A hit stuns a mob for a moment – it stops and cannot
 * attack. The time grows with the weapon's impact; hits in quick succession build up a stun reduction so a target cannot
 * be held forever, and the reduction wears off again after a pause.
 */
public final class Stun {
    /** Stun of at least this long (seconds) is a long stun, capped at this. */
    public static final float LONG = 0.83F;

    private float reduction;
    private boolean decreasing;

    /**
     * Stun time of a hit in seconds (0 = no stun) and registers the hit for the reduction.
     *
     * @param impact              weapon impact (iron sword 0.9, greatsword 3.6)
     * @param knockbackResistance the target's knockback resistance (0..1)
     */
    public float hit(float impact, double knockbackResistance) {
        float total = (0.25F + impact * 0.1F) * (1.0F - reduction);
        float time = 0.0F;
        if (total >= 0.075F) {
            time = total >= LONG ? LONG : total - 0.1F;
            time *= (float) (1.0 - Math.clamp(knockbackResistance, 0.0, 1.0));
        }
        decreasing = true;
        if (time > 0.0F) {
            reduction = Math.min(1.0F, reduction + Math.max((1.0F - reduction) * 0.8F, 0.5F));
        }
        return Math.max(0.0F, time);
    }

    /** One tick: right after hits the reduction fades quickly, then it stays at 0 (no stun armor). */
    public void tick() {
        if (decreasing) {
            reduction -= 0.1F * (1.1F - reduction * reduction);
            if (reduction < 0.0F) {
                reduction = 0.0F;
                decreasing = false;
            }
        }
    }

    public float reduction() {
        return reduction;
    }

    /** Whether this state can be forgotten (no reduction left). */
    public boolean idle() {
        return !decreasing && reduction <= 0.0F;
    }
}
