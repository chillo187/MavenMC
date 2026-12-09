package net.mavenmc.backpacks.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Drawing kit of the True Backpacks screens (R5 UI overhaul, owner decisions 2026-12-09): the shapes of the reference
 * (Backpacked) in vanilla greys, drawn from plain fills – no third-party textures. Panels have a black outline with cut
 * corners, a dark frame, a light-grey inside with bevel and an optional dashed inner line; slots are vanilla insets.
 */
final class BackpackStyle {
    static final int OUTLINE = 0xFF000000;
    static final int FRAME = 0xFF373737;
    static final int PARCHMENT = 0xFFC6C6C6;
    static final int PARCHMENT_LIGHT = 0xFFFFFFFF;
    static final int PARCHMENT_SHADE = 0xFF8B8B8B;
    static final int DASH = 0xFF8B8B8B;
    static final int SLOT = 0xFF8B8B8B;
    static final int SLOT_DARK = 0xFF373737;
    static final int SLOT_LIGHT = 0xFFFFFFFF;
    static final int SLOT_HOVER = 0xFF9C9C9C;
    /** Text and icon colour on parchment. */
    static final int INK = 0xFF404040;
    static final int INK_SOFT = 0xFF707070;
    static final int LAMP_ON = 0xFF4CC24C;
    static final int LAMP_ON_LIGHT = 0xFFB9F2B0;
    static final int LAMP_OFF = 0xFF555555;
    static final int HOLD_FILL = 0xD83FA83F;
    static final int HOLD_EDGE = 0xFF7EE87E;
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

    /**
     * Dashed rectangle (outer size {@code w x h}) with a dot in every corner and 2-pixel dashes spaced evenly and
     * symmetrically along each side, so all four sides look the same.
     */
    static void dashedRect(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + 1, y + 1, DASH);
        g.fill(x + w - 1, y, x + w, y + 1, DASH);
        g.fill(x, y + h - 1, x + 1, y + h, DASH);
        g.fill(x + w - 1, y + h - 1, x + w, y + h, DASH);
        dashes(g, x, y, w, true);
        dashes(g, x, y + h - 1, w, true);
        dashes(g, x, y, h, false);
        dashes(g, x + w - 1, y, h, false);
    }

    /** Dashes between the two corner dots of one side ({@code length} includes the corners). */
    private static void dashes(GuiGraphicsExtractor g, int x, int y, int length, boolean horizontal) {
        int inner = length - 4; // keep a 1-pixel gap after each corner dot
        if (inner < 2) {
            return;
        }
        int count = (inner + 2) / 4;
        int used = count * 4 - 2;
        int start = 2 + (inner - used) / 2;
        for (int i = 0; i < count; i++) {
            int at = start + i * 4;
            if (horizontal) {
                g.fill(x + at, y, x + at + 2, y + 1, DASH);
            } else {
                g.fill(x, y + at, x + 1, y + at + 2, DASH);
            }
        }
    }

    /** Panel whose dashed line only encloses the given inner area (for panels partly hidden under another one). */
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int dashX, int dashY, int dashW, int dashH) {
        panel(g, x, y, w, h, false);
        dashedRect(g, dashX, dashY, dashW, dashH);
    }

    /** Slot inset; {@code x, y} is the outer corner, {@code size} 18 for item slots. */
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

    /** Hold-to-unlock progress: a strong green fill with a bright rising edge, clearly visible over the lock. */
    static void holdFill(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        if (y1 <= y0) {
            return;
        }
        graphics.fill(x0, y0, x1, y1, HOLD_FILL);
        graphics.fill(x0, y0, x1, y0 + 1, HOLD_EDGE);
    }
}
