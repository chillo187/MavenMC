package net.mavenmc.healthbar.bar;

import java.util.Locale;

/** Health as text: {@code 14 / 20} (one decimal only when needed, like the reference) or percent. */
public final class HealthText {
    public enum Mode {
        NONE,
        VALUE,
        PERCENT
    }

    private HealthText() {
    }

    public static String format(float health, float max, Mode mode) {
        return switch (mode) {
            case NONE -> "";
            case VALUE -> number(health) + " / " + number(max);
            case PERCENT -> percent(health, max) + "%";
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

    /** {@code 3}, {@code 2.5}: one decimal, ".0" dropped; tiny rests round up so a living entity never shows 0. */
    public static String number(float value) {
        if (value > 0.0F && value < 0.05F) {
            value = 0.1F;
        }
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
