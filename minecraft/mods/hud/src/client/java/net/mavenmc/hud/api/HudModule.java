package net.mavenmc.hud.api;

import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * One element of True HUD (e.g. armor, effects, FPS). The framework places, scales and hides modules and draws
 * their background; a module only fills its own box, starting at (0, 0) in unscaled GUI pixels.
 *
 * <p>Keep {@link #render} cheap: compute values in {@link #tick} (20 times per second) and only draw them in
 * {@link #render} (every frame), without creating new objects there.
 */
public interface HudModule {
    /** Unique id, {@code "<mod id>:<name>"}; used as key in the config file. Never change it after release. */
    String id();

    /** Name shown in the settings and the HUD editor. */
    Component name();

    /** Place and style before the player changes anything. */
    ModuleLayout defaultLayout();

    /** Update cached values; called once per client tick while a world is open. */
    default void tick(Minecraft minecraft) {
    }

    /** Whether there is anything to show right now (e.g. no effects active → nothing to draw). */
    boolean hasContent(Minecraft minecraft);

    /** Width of the module box in unscaled GUI pixels, without the background padding. */
    int width(Minecraft minecraft);

    /** Height of the module box in unscaled GUI pixels, without the background padding. */
    int height(Minecraft minecraft);

    /**
     * Draws the module with its top-left corner at (0, 0).
     *
     * @param textColor colour for text as ARGB, chosen by the player
     */
    void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor);
}
