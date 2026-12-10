package net.mavenmc.healthbar.bar;

import java.util.Locale;

/** Health as text: {@code 14 / 20} (one decimal only when needed, like the reference) or percent. */
public final class HealthText {
    public enum Mode {
        NONE,
        VALUE,
        PERCENT,
        /** "40x" left of the big heart; only for the single-heart types 8 and 9 (owner request 2026-12-09). */
        COUNT
    }

    /** Whether a mode can be used with a bar type (COUNT only with the big single heart). */
    public static boolean allowed(Mode mode, BarType type) {
        return mode != Mode.COUNT || type.kind() == BarType.Kind.SINGLE_HEART;
    }

    private HealthText() {
    }

    public static String format(float health, float max, Mode mode) {
        return switch (mode) {
            case NONE -> "";
            case VALUE -> number(health) + " / " + number(max);
            case PERCENT -> percent(health, max) + "%";
            case COUNT -> number(health) + "x";
        };
    }

    /** Whole percent, never 0 while the entity still has health and never 100 while it is hurt. */
    public static int percent(float health, float max) {
        if (max <= 0.0F || health <= 0.0F) {
            return 0;
        }
        int percent = Math.round(health / max * 100.0F);
        if (percent == 0) {
            return 1;
        }
        if (percent >= 100 && health < max) {
            return 99;
        }
        return Math.min(percent, 100);
    }

    /** Damage number text: {@link #number} or, without decimals, rounded to a whole number (at least 1). */
    public static String damage(float value, boolean decimals) {
        if (decimals) {
            return number(value);
        }
        return String.valueOf(value > 0.0F ? Math.max(1, Math.round(value)) : Math.round(value));
    }

    /** {@code 3}, {@code 2.5}: one decimal, ".0" dropped; tiny rests round up so a living entity never shows 0. */
    public static String number(float value) {
        if (value > 0.0F && value < 0.05F) {
            value = 0.1F;
        }
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
