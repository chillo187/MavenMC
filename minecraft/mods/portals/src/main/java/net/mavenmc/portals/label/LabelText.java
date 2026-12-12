package net.mavenmc.portals.label;

import java.util.Map;
import net.mavenmc.portals.color.PortalColor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

/**
 * The visible text of a name tag, built the same way on the server (floating text) and on the client (text under the
 * crosshair): the name, or "→ " plus the destination (the counterpart's name, else a dimension name).
 *
 * @param text      the name, or the destination portal's name; empty if the destination is only a dimension
 * @param dimension translation key of the destination dimension (used when {@code text} is empty)
 * @param arrow     destination mode
 * @param rgb       text colour
 */
public record LabelText(String text, String dimension, boolean arrow, int rgb) {
    /** Vanilla sign text colours of the dyes (readable on dark and light backgrounds). */
    private static final Map<String, Integer> DYE_TEXT = Map.ofEntries(
            Map.entry("white", 0xFFFFFF), Map.entry("orange", 0xFF681F), Map.entry("magenta", 0xFF00FF),
            Map.entry("light_blue", 0x9AC0CD), Map.entry("yellow", 0xFFFF00), Map.entry("lime", 0xBFFF00),
            Map.entry("pink", 0xFF69B4), Map.entry("gray", 0x808080), Map.entry("light_gray", 0xD3D3D3),
            Map.entry("cyan", 0x00FFFF), Map.entry("purple", 0xA020F0), Map.entry("blue", 0x0000FF),
            Map.entry("brown", 0x8B4513), Map.entry("green", 0x00FF00), Map.entry("red", 0xFF0000), Map.entry("black", 0x000000));

    public Component component() {
        Component body = text.isEmpty() ? Component.translatable(dimension) : Component.literal(text);
        Component full = arrow ? Component.literal("→ ").append(body) : body;
        return Component.empty().append(full).withStyle(style -> style.withColor(TextColor.fromRgb(rgb)));
    }

    /** The text colour of a tag colour choice; {@code portal} follows the portal's colour (purple for the original). */
    public static int rgb(String choice, PortalColor portalColor) {
        if (PortalLabel.PORTAL.equals(choice)) {
            return DYE_TEXT.getOrDefault(portalColor == PortalColor.VANILLA ? "purple" : portalColor.getSerializedName(), 0xFFFFFF);
        }
        return DYE_TEXT.getOrDefault(choice, 0xFFFFFF);
    }
}
