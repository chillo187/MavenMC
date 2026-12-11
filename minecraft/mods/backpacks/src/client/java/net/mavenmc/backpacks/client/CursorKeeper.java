package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps the mouse where it was when the backpack switches to a module screen and back (owner bug report 2026-12-11).
 * The server closes the old menu before it opens the new one, so the client grabs the mouse for a moment and lets it go
 * again in the middle of the window. The position is remembered on the click and put back once the new screen is open.
 */
final class CursorKeeper {
    private static Screen from;
    private static double x;
    private static double y;
    private static int ticksLeft;

    private CursorKeeper() {
    }

    /** Called on the click that opens the other screen. */
    static void remember(Minecraft minecraft) {
        from = minecraft.gui.screen();
        x = minecraft.mouseHandler.xpos();
        y = minecraft.mouseHandler.ypos();
        ticksLeft = 40;
    }

    static void tick(Minecraft minecraft) {
        if (ticksLeft <= 0) {
            return;
        }
        ticksLeft--;
        Screen screen = minecraft.gui.screen();
        if (screen != null && screen != from && (screen instanceof BackpackScreen || screen instanceof ModuleScreen)) {
            InputConstants.releaseMouse(minecraft.getWindow(), x, y);
            ticksLeft = 0;
            from = null;
        }
    }
}
