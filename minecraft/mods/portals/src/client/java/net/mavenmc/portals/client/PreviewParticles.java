package net.mavenmc.portals.client;

import java.util.List;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.style.PortalParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/**
 * Particles in the designer preview (owner feedback 2026-12-12): the chosen vanilla particle texture, tinted in the
 * portal colour, rising, falling or drifting over the portal cells. Computed from the clock alone – no state, no ticking.
 */
final class PreviewParticles {
    private static final int LIFE_MS = 1400;

    private PreviewParticles() {
    }

    /** {@code cells}: screen x/y of every portal cell; {@code cell}: cell size in pixels. */
    static void draw(GuiGraphicsExtractor graphics, List<int[]> cells, int cell, PortalParticle particle, PortalColor color,
                     int minX, int minY, int maxX, int maxY) {
        if (cells.isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = sprite(particle);
        int rgb = color == PortalColor.VANILLA ? defaultColor(particle) : 0xFF000000 | Math.round(color.red() * 255) << 16
                | Math.round(color.green() * 255) << 8 | Math.round(color.blue() * 255);
        int size = Math.max(3, cell / 2);
        int count = Math.min(16, Math.max(5, cells.size()));
        long now = System.currentTimeMillis();
        for (int k = 0; k < count; k++) {
            long clock = now + k * 997L;
            long cycle = clock / LIFE_MS;
            float t = (clock % LIFE_MS) / (float) LIFE_MS;
            long hash = mix(cycle * 31 + k);
            int[] base = cells.get((int) Math.floorMod(hash, (long) cells.size()));
            float fx = ((hash >>> 8) & 0xFF) / 255.0F;
            float fy = ((hash >>> 16) & 0xFF) / 255.0F;
            float dx = (((hash >>> 24) & 0xFF) / 255.0F - 0.5F) * cell * 1.5F;
            float dy = switch (motion(particle)) {
                case RISE -> -t * cell * 1.5F;
                case FALL -> t * cell * 1.5F;
                case DRIFT -> (((hash >>> 32) & 0xFF) / 255.0F - 0.5F) * cell * 1.5F;
            };
            int px = Math.round(base[0] + fx * cell + dx * t - size / 2.0F);
            int py = Math.round(base[1] + fy * cell + dy - size / 2.0F);
            px = Math.max(minX, Math.min(maxX - size, px));
            py = Math.max(minY, Math.min(maxY - size, py));
            int alpha = Math.round((1.0F - t) * 255);
            int argb = alpha << 24 | (rgb & 0xFFFFFF);
            if (sprite != null) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, px, py, size, size, argb);
            } else {
                graphics.fill(px, py, px + 2, py + 2, argb);
            }
        }
    }

    private enum Motion { RISE, FALL, DRIFT }

    private static Motion motion(PortalParticle particle) {
        return switch (particle) {
            case FLAME, SOUL_FIRE_FLAME, SMOKE, LAVA, END_ROD, GLOW, ELECTRIC_SPARK, HAPPY_VILLAGER -> Motion.RISE;
            case SPLASH, DRIPPING_WATER, DRIPPING_LAVA, SNOWFLAKE, CHERRY_LEAVES -> Motion.FALL;
            default -> Motion.DRIFT;
        };
    }

    private static int defaultColor(PortalParticle particle) {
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

    /** The vanilla particle texture; a plain dot if the texture cannot be found. */
    private static TextureAtlasSprite sprite(PortalParticle particle) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        if (!(texture instanceof TextureAtlas atlas)) {
            return null;
        }
        String name = switch (particle) {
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
        TextureAtlasSprite sprite = atlas.getSprite(Identifier.withDefaultNamespace(name));
        if (sprite == atlas.missingSprite()) {
            sprite = atlas.getSprite(Identifier.withDefaultNamespace("generic_2"));
        }
        return sprite == atlas.missingSprite() ? null : sprite;
    }

    private static long mix(long value) {
        long z = value * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
