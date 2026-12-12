package net.mavenmc.essentials.client.gameplay;

import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BarDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Armor and hearts above 20 (package G2, owner decision 2026-12-12), each with its own setting:
 * <ul>
 *   <li>Classic: more rows directly above (hearts: vanilla's own rows; armor: one more row per 20).</li>
 *   <li>Compressed: one row for the current layer of 20, "2x", "3x" … to its left.</li>
 *   <li>Golden: one row; the second layer as a gold outline on the black contour of the icons (icons stay vanilla).</li>
 * </ul>
 * Vanilla draws the icons; {@code HudMixin} only hands it the values of the visible row and calls the drawing here.
 * Absorption (golden apple) is left to vanilla: yellow hearts in their own rows, shaking as usual.
 */
public final class BarDisplays {
    private static final Identifier ARMOR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
    private static final Identifier ARMOR_HALF = Identifier.withDefaultNamespace("hud/armor_half");
    private static final Identifier ARMOR_OUTLINE_FULL = TrueEssentials.id("hud/armor_outline_full");
    private static final Identifier ARMOR_OUTLINE_HALF = TrueEssentials.id("hud/armor_outline_half");
    private static final Identifier HEART_OUTLINE_FULL = TrueEssentials.id("hud/heart_outline_full");
    private static final Identifier HEART_OUTLINE_HALF = TrueEssentials.id("hud/heart_outline_half");
    /** Points per row: 10 icons of 2. */
    private static final int ROW = 20;
    private static final int ICONS = 10;

    private BarDisplays() {
    }

    private static BarDisplay armorMode() {
        return TrueEssentialsClient.CONFIG.get().gameplay().armorDisplay();
    }

    private static BarDisplay heartMode() {
        return TrueEssentialsClient.CONFIG.get().gameplay().heartDisplay();
    }

    /** 1 for 0..20, 2 for 21..40 … */
    static int layer(int value) {
        return value > ROW ? Mth.ceil(value / (float) ROW) : 1;
    }

    private static int health(Player player) {
        return Mth.ceil(player.getHealth());
    }

    // ---------------------------------------------------------------- hearts

    /** Max health vanilla lays the hearts out for (decides the rows, and with it where armor sits). */
    public static float maxHealth(Player player, float maxHealth) {
        BarDisplay mode = heartMode();
        if (mode == BarDisplay.CLASSIC || maxHealth <= ROW) {
            return maxHealth;
        }
        if (mode == BarDisplay.GOLDEN) {
            return ROW;
        }
        return Math.min(ROW, maxHealth - ROW * (layer(health(player)) - 1));
    }

    /** Health (or the blinking "display" health) vanilla draws in the visible row. */
    public static int heartValue(Player player, int value) {
        BarDisplay mode = heartMode();
        if (mode == BarDisplay.CLASSIC || player.getMaxHealth() <= ROW && value <= ROW) {
            return value;
        }
        if (mode == BarDisplay.GOLDEN) {
            return Math.min(value, ROW);
        }
        return Mth.clamp(value - ROW * (layer(health(player)) - 1), 0, ROW);
    }

    /** A health value as it shows in the visible heart row (AppleSkin's health preview, package G1). */
    public static float shownHealth(Player player, float value) {
        BarDisplay mode = heartMode();
        if (mode == BarDisplay.CLASSIC || player.getMaxHealth() <= ROW && value <= ROW) {
            return value;
        }
        if (mode == BarDisplay.GOLDEN) {
            return Math.min(value, ROW);
        }
        return Mth.clamp(value - ROW * (layer(health(player)) - 1), 0, ROW);
    }

    /** After vanilla drew the hearts: gold outlines or the layer label. */
    public static void afterHearts(GuiGraphicsExtractor graphics, Player player, int left, int top, int regeneratingHeartIndex) {
        BarDisplay mode = heartMode();
        int health = health(player);
        int layer = layer(health);
        if (mode == BarDisplay.CLASSIC || layer < 2) {
            return;
        }
        if (mode == BarDisplay.GOLDEN) {
            int extra = health - ROW * (layer - 1);
            for (int i = 0; i < ICONS && i * 2 < extra; i++) {
                int y = top + (i == regeneratingHeartIndex ? -2 : 0);
                outline(graphics, i * 2 + 1 == extra ? HEART_OUTLINE_HALF : HEART_OUTLINE_FULL, left + i * 8, y);
            }
            if (layer >= 3) {
                label(graphics, layer, left, top);
            }
        } else {
            label(graphics, layer, left, top);
        }
    }

    // ---------------------------------------------------------------- armor

    /** Armor value vanilla draws in its row. */
    public static int armorValue(int armor) {
        if (armor <= ROW) {
            return armor;
        }
        return switch (armorMode()) {
            case CLASSIC, GOLDEN -> ROW;
            case COMPRESSED -> armor - ROW * (layer(armor) - 1);
        };
    }

    /** After vanilla drew the armor row (at its own position): more rows, gold outlines or the layer label. */
    public static void afterArmor(GuiGraphicsExtractor graphics, Player player, int top, int rows, int rowHeight, int left) {
        int armor = player.getArmorValue();
        if (armor <= ROW) {
            return;
        }
        int y = top - (rows - 1) * rowHeight - 10;
        int layer = layer(armor);
        switch (armorMode()) {
            case CLASSIC -> {
                for (int row = 1; row < layer; row++) {
                    int extra = Math.min(ROW, armor - ROW * row);
                    for (int i = 0; i < ICONS && i * 2 < extra; i++) {
                        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, i * 2 + 1 == extra ? ARMOR_HALF : ARMOR_FULL, left + i * 8, y - row * 10, 9, 9);
                    }
                }
            }
            case COMPRESSED -> label(graphics, layer, left, y);
            case GOLDEN -> {
                int extra = armor - ROW * (layer - 1);
                for (int i = 0; i < ICONS && i * 2 < extra; i++) {
                    outline(graphics, i * 2 + 1 == extra ? ARMOR_OUTLINE_HALF : ARMOR_OUTLINE_FULL, left + i * 8, y);
                }
                if (layer >= 3) {
                    label(graphics, layer, left, y);
                }
            }
        }
    }

    // ---------------------------------------------------------------- drawing

    private static void outline(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, 9, 9);
    }

    /** "2x", "3x" … left of the row. */
    private static void label(GuiGraphicsExtractor graphics, int layer, int left, int y) {
        Font font = Minecraft.getInstance().font;
        String text = layer + "x";
        graphics.text(font, text, left - font.width(text) - 2, y + 1, 0xFFFFFFFF, true);
    }
}
