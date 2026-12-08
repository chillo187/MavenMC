package net.mavenmc.healthbar.config;

import java.util.Locale;

/** Colour of a damage number by the size of the hit (spec 13.3): small gold, medium red, big dark red. */
public final class DamageColors {
    public static final float SMALL = 2.0F;
    public static final float MEDIUM = 8.0F;
    public static final float LARGE = 16.0F;

    private DamageColors() {
    }

    /** {@code #RRGGBB} (or {@code RRGGBB}) to an RGB int, or -1 when it is no colour. */
    public static int parse(String text) {
        if (text == null) {
            return -1;
        }
        String hex = text.trim().toUpperCase(Locale.ROOT);
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6 || !hex.chars().allMatch(c -> Character.digit(c, 16) >= 0)) {
            return -1;
        }
        return Integer.parseInt(hex, 16);
    }

    /** Opaque ARGB colour for a hit of {@code damage}, blended between the three colours. */
    public static int forDamage(float damage, int small, int medium, int large) {
        int rgb;
        if (damage < SMALL) {
            rgb = small;
        } else if (damage < MEDIUM) {
            rgb = lerp(small, medium, (damage - SMALL) / (MEDIUM - SMALL));
        } else if (damage < LARGE) {
            rgb = lerp(medium, large, (damage - MEDIUM) / (LARGE - MEDIUM));
        } else {
            rgb = large;
        }
        return 0xFF000000 | rgb;
    }

    public static int forDamage(float damage, HealthBarConfig config) {
        return forDamage(damage, Math.max(0, parse(config.colorSmall())), Math.max(0, parse(config.colorMedium())),
                Math.max(0, parse(config.colorLarge())));
    }

    static int lerp(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int g = Math.round(((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return r << 16 | g << 8 | bl;
    }
}
