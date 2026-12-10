package net.mavenmc.hud.api;

import net.minecraft.network.chat.Component;

/**
 * Where an {@link InspectorProvider} puts its lines. The Inspector shows at most 8 detail lines in total; lines
 * beyond that are dropped.
 *
 * @since True HUD 0.2.0
 */
public interface InspectorLines {
    /** A grey line, like the Inspector's own detail lines. */
    void add(Component text);

    /** A line in the given colour (ARGB, e.g. {@code 0xFF55FF55}). */
    void add(Component text, int argb);
}
