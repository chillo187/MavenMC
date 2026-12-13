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

    /** Featherstep: chance per level that a footstep causes no vibration (75 % at III). */
    public static final float FEATHERSTEP_CHANCE_PER_LEVEL = 0.25f;
    /** Vein Miner: connected ores mined in addition, per level (4/8/12). */
    public static final int VEIN_BLOCKS_PER_LEVEL = 4;
    /** Last Stand: triggers at or below this share of health. */
    public static final float LAST_STAND_HEALTH = 0.25f;
    /** Last Stand: ticks until it can trigger again (60 s). */
    public static final int LAST_STAND_COOLDOWN = 1200;

    /** Last Stand: Resistance II lasts 2/3/4 seconds. */
    public static int lastStandTicks(int level) {
        return 20 * (1 + level);
    }

    /** Counterguard: Strength I after a block lasts 1.5/3 seconds. */
    public static int counterguardTicks(int level) {
        return 30 * level;
    }

    /** Smartstop: speed kept per tick while braking. */
    public static final double SMARTSTOP_FACTOR = 0.9;

    /** Glider: share of the downward speed kept per tick (98/96/94 %). */
    public static double gliderFactor(int level) {
        return 1.0 - 0.02 * level;
    }
}
