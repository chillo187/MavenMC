package net.mavenmc.perspective.client;

import net.mavenmc.perspective.view.AimMath;
import net.mavenmc.perspective.view.View;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Short name of the view above the hotbar after every change (owner decisions: shadow, no box; cyan since 2026-12-10).
 * Shown for 1.5 s real time, so on a very slow machine (software rendering with shaders) a screenshot may miss it. */
public final class ViewName {
    /** The cyan of the True mod icons. */
    private static final int COLOR = 0x22D3EE;
    private static final double SECONDS = 1.5;
    private static final double FADE = 0.4;
    /** One line above the place of vanilla's short messages, so both stay readable. */
    private static final int BOTTOM_OFFSET = 84;
    private static final int MIN_ALPHA = 8;

    private static String text = "";
    private static long shownAt;

    private ViewName() {
    }

    static void show(View view) {
        if (TruePerspectiveClient.config().showName()) {
            text = view.displayName(TruePerspectiveClient.config().side());
            shownAt = System.nanoTime();
        }
    }

    /** The name on the screen, or an empty string (client game test). */
    public static String visibleText() {
        return alpha() >= MIN_ALPHA ? text : "";
    }

    private static int alpha() {
        return text.isEmpty() ? 0 : AimMath.nameAlpha((System.nanoTime() - shownAt) / 1.0e9, SECONDS, FADE);
    }

    static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        FrameTimer.frame();
        int alpha = alpha();
        if (alpha < MIN_ALPHA) {
            return;
        }
        var font = Minecraft.getInstance().font;
        graphics.text(font, text, (graphics.guiWidth() - font.width(text)) / 2, graphics.guiHeight() - BOTTOM_OFFSET,
                alpha << 24 | COLOR, true);
    }
}
