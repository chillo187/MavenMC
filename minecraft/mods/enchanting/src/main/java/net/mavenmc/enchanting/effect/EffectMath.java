package net.mavenmc.enchanting.effect;

/** Plain numbers of the new enchantments, kept free of game classes so unit tests can check them. */
public final class EffectMath {
    public static final float QUICKDRAW_SPEED_PER_LEVEL = 0.15f;

    private EffectMath() {
    }

    /** Freeze: frozen ticks added to the current ones, never above fully frozen, never lowered. */
    public static int frozenTicks(int current, int added, int fullyFrozen) {
        return Math.max(current, Math.min(fullyFrozen, current + added));
    }

    /** Quickdraw: drawing ticks counted 15 % faster per level. */
    public static int quickdrawTicks(int ticks, int level) {
        if (level <= 0 || ticks <= 0) {
            return ticks;
        }
        return (int) Math.ceil(ticks * (1.0f + QUICKDRAW_SPEED_PER_LEVEL * level));
    }
}
