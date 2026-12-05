package net.mavenmc.hud.layout;

import net.mavenmc.hud.config.HudConfig.DurabilityStyle;

/** Durability texts and colours for the item modules. Pure maths, unit-tested. */
public final class Durability {
    private Durability() {
    }

    /** Remaining durability points. */
    public static int remaining(int damage, int maxDamage) {
        return Math.max(0, maxDamage - damage);
    }

    /** Remaining durability in percent (0–100), rounded down; 100 for undamageable items (max 0). */
    public static int percent(int damage, int maxDamage) {
        if (maxDamage <= 0) {
            return 100;
        }
        return remaining(damage, maxDamage) * 100 / maxDamage;
    }

    /** Text for the chosen style; empty for {@link DurabilityStyle#BAR}. */
    public static String text(DurabilityStyle style, int damage, int maxDamage) {
        return switch (style) {
            case PERCENT -> percent(damage, maxDamage) + "%";
            case VALUE -> Integer.toString(remaining(damage, maxDamage));
            case BAR -> "";
        };
    }

    /** Whether the item is low enough to blink as warning ({@code warnPercent} 0 = never). */
    public static boolean isLow(int damage, int maxDamage, int warnPercent) {
        return warnPercent > 0 && maxDamage > 0 && percent(damage, maxDamage) < warnPercent;
    }

    /** Colour from green (full) over yellow (half) to red (broken) as opaque ARGB. */
    public static int color(int damage, int maxDamage) {
        float fraction = maxDamage <= 0 ? 1f : remaining(damage, maxDamage) / (float) maxDamage;
        int red;
        int green;
        if (fraction >= 0.5f) {
            red = Math.round((1f - fraction) * 2f * 255f);
            green = 255;
        } else {
            red = 255;
            green = Math.round(fraction * 2f * 255f);
        }
        return 0xFF000000 | red << 16 | green << 8 | 0x40;
    }
}
