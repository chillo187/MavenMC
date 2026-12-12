package net.mavenmc.portals.client;

import net.mavenmc.portals.style.PortalParticle;

/**
 * Particle helpers for the designer's 3D preview (owner feedback 2026-12-12): texture, default colour and motion of the
 * chosen vanilla particle.
 */
final class PreviewParticles {
    private PreviewParticles() {
    }

    enum Motion { RISE, FALL, DRIFT }

    static Motion motion(PortalParticle particle) {
        return switch (particle) {
            case FLAME, SOUL_FIRE_FLAME, SMOKE, LAVA, END_ROD, GLOW, ELECTRIC_SPARK, HAPPY_VILLAGER -> Motion.RISE;
            case SPLASH, DRIPPING_WATER, DRIPPING_LAVA, SNOWFLAKE, CHERRY_LEAVES -> Motion.FALL;
            default -> Motion.DRIFT;
        };
    }

    static int defaultColor(PortalParticle particle) {
        return switch (particle) {
            case PORTAL, REVERSE_PORTAL -> 0xFFB45CFF;
            case SPLASH, DRIPPING_WATER -> 0xFF3F76E4;
            case DRIPPING_LAVA -> 0xFFFF6A00;
            case SMOKE -> 0xFF606060;
            case GLOW -> 0xFF5FFFD5;
            case ELECTRIC_SPARK -> 0xFFFFF27A;
            default -> 0xFFFFFFFF;
        };
    }

    static String spriteName(PortalParticle particle) {
        return switch (particle) {
            case FLAME -> "flame";
            case SOUL_FIRE_FLAME -> "soul_fire_flame";
            case LAVA -> "lava";
            case SPLASH -> "splash_1";
            case DRIPPING_WATER, DRIPPING_LAVA -> "drip_hang";
            case END_ROD -> "glitter_6";
            case ENCHANT -> "sga_m";
            case HAPPY_VILLAGER -> "glint";
            case GLOW, ELECTRIC_SPARK -> "glow";
            case SMOKE -> "generic_5";
            case CHERRY_LEAVES -> "cherry_3";
            default -> "generic_2";
        };
    }

    static long mix(long value) {
        long z = value * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
