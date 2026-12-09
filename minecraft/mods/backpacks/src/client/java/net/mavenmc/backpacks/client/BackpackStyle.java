package net.mavenmc.backpacks.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Drawing kit of the True Backpacks screens (R5 UI overhaul, owner decision 2026-12-09): a warm parchment look after
 * the reference (Backpacked), drawn from plain fills – no third-party textures. Panels have a dark outline with cut
 * corners, a brown frame, a light parchment inside with bevel and an optional dashed inner line; slots are tan insets.
 */
final class BackpackStyle {
    static final int OUTLINE = 0xFF2B2118;
    static final int FRAME = 0xFF5C4A3A;
    static final int PARCHMENT = 0xFFE9DDC4;
    static final int PARCHMENT_LIGHT = 0xFFF6EEDD;
    static final int PARCHMENT_SHADE = 0xFFD6C6A6;
    static final int DASH = 0xFFC4B290;
    static final int SLOT = 0xFFBFB09A;
    static final int SLOT_DARK = 0xFF8E7F6A;
    static final int SLOT_LIGHT = 0xFFDDD1BC;
    static final int SLOT_HOVER = 0xFFCFC2AC;
    /** Text and icon colour on parchment. */
    static final int INK = 0xFF4A3B2E;
    static final int INK_SOFT = 0xFF8A7560;
    static final int LAMP_ON = 0xFF4CC24C;
    static final int LAMP_ON_LIGHT = 0xFFB9F2B0;
    static final int LAMP_OFF = 0xFF7A6A58;
    static final int PROGRESS = 0xFF5DAE4A;

    private BackpackStyle() {
    }

    /** Parchment panel with outline, frame, bevel and (optionally) a dashed line 5 pixels inside. */
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean dashed) {
        g.fill(x + 1, y, x + w - 1, y + h, OUTLINE);
        g.fill(x, y + 1, x + w, y + h - 1, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FRAME);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, PARCHMENT);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, PARCHMENT_LIGHT);
        g.fill(x + 3, y + 3, x + 4, y + h - 3, PARCHMENT_LIGHT);
        g.fill(x + 3, y + h - 4, x + w - 3, y + h - 3, PARCHMENT_SHADE);
        g.fill(x + w - 4, y + 4, x + w - 3, y + h - 3, PARCHMENT_SHADE);
        if (dashed) {
            dashedRect(g, x + 5, y + 5, w - 10, h - 10);
        }
    }

    static void dashedRect(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int i = 1; i < w - 1; i += 4) {
            int len = Math.min(2, w - 1 - i);
            g.fill(x + i, y, x + i + len, y + 1, DASH);
            g.fill(x + i, y + h - 1, x + i + len, y + h, DASH);
        }
        for (int i = 1; i < h - 1; i += 4) {
            int len = Math.min(2, h - 1 - i);
            g.fill(x, y + i, x + 1, y + i + len, DASH);
            g.fill(x + w - 1, y + i, x + w, y + i + len, DASH);
        }
    }

    /** Tan slot inset; {@code x, y} is the outer corner, {@code size} 18 for item slots. */
    static void slot(GuiGraphicsExtractor g, int x, int y, int size, boolean hovered) {
        g.fill(x, y, x + size, y + size, SLOT_DARK);
        g.fill(x + 1, y + 1, x + size, y + size, SLOT_LIGHT);
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, hovered ? SLOT_HOVER : SLOT);
    }

    /** Raised parchment button face (toolbar buttons, design rows). */
    static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hovered, boolean selected) {
        g.fill(x, y, x + w, y + h, selected ? INK : SLOT_DARK);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hovered ? PARCHMENT_LIGHT : PARCHMENT);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, PARCHMENT_SHADE);
    }

    /** Round lamp, 5x5: green when on, brown when off. */
    static void lamp(GuiGraphicsExtractor g, int x, int y, boolean on) {
        g.fill(x + 1, y, x + 4, y + 5, OUTLINE);
        g.fill(x, y + 1, x + 5, y + 4, OUTLINE);
        g.fill(x + 1, y + 1, x + 4, y + 4, on ? LAMP_ON : LAMP_OFF);
        if (on) {
            g.fill(x + 1, y + 1, x + 2, y + 2, LAMP_ON_LIGHT);
        }
    }

    /** Vanilla window (grey) for the player inventory part, drawn like the vanilla container background. */
    static void vanillaPanel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        g.fill(x + 1, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 3, y + h - 2, 0xFFFFFFFF);
        g.fill(x + 3, y + h - 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
    }

    static void vanillaSlot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
