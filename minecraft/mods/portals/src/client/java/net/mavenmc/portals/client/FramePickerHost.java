package net.mavenmc.portals.client;

import net.minecraft.client.gui.screens.Screen;

/** A designer screen that lets the player choose a frame block in the {@link FramePickerScreen}. */
interface FramePickerHost {
    /** Id of the frame block chosen now. */
    String currentFrame();

    /** The player chose this frame block; the picker has already returned to {@link #screen()}. */
    void pickFrame(String blockId);

    Screen screen();
}
