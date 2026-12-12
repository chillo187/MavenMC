package net.mavenmc.portals.label;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.mavenmc.portals.link.PortalBox;

/**
 * The name tag of a portal (TP8c, owner request 2026-12-12), set in the portal editor.
 *
 * @param dimension   dimension of the portal
 * @param box         the portal's blocks
 * @param anchor      the block the tag was set on (used to notice a destroyed portal)
 * @param name        the name (at most {@link #MAX_NAME} characters); may be empty when {@code destination} is on
 * @param color       text colour: {@code white}, {@code portal} (follows the portal colour) or a dye name
 * @param range       visible up to this many blocks, or 0 = only while the player aims at the portal
 * @param destination show the destination ("→ Village") instead of the name
 * @param lying       the portal lies on the floor (the text then floats above its middle)
 */
public record PortalLabel(String dimension, PortalBox box, long anchor, String name, String color, int range, boolean destination,
                          boolean lying) {
    public static final int MAX_NAME = 32;
    public static final String WHITE = "white";
    public static final String PORTAL = "portal";
    /** Selectable ranges; 0 = only when aimed at. */
    public static final List<Integer> RANGES = List.of(0, 8, 16, 32, 64);
    public static final int DEFAULT_RANGE = 16;
    /** Colour choices in the editor's order: white, portal colour, then the 16 dyes. */
    public static final List<String> COLORS = List.of(WHITE, PORTAL, "orange", "magenta", "light_blue", "yellow", "lime", "pink",
            "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    public static final Codec<PortalLabel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(PortalLabel::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(PortalLabel::box),
            Codec.LONG.fieldOf("anchor").forGetter(PortalLabel::anchor),
            Codec.string(0, MAX_NAME).fieldOf("name").forGetter(PortalLabel::name),
            Codec.STRING.optionalFieldOf("color", WHITE).forGetter(PortalLabel::color),
            Codec.intRange(0, 64).optionalFieldOf("range", DEFAULT_RANGE).forGetter(PortalLabel::range),
            Codec.BOOL.optionalFieldOf("destination", false).forGetter(PortalLabel::destination),
            Codec.BOOL.optionalFieldOf("lying", false).forGetter(PortalLabel::lying)
    ).apply(instance, PortalLabel::new));

    public boolean onlyWhenAimed() {
        return range == 0;
    }

    /** Whether the editor's values make a valid tag (known colour and range, a name unless the destination is shown). */
    public static boolean valid(String name, String color, int range, boolean destination) {
        return name.length() <= MAX_NAME && COLORS.contains(color) && RANGES.contains(range) && (destination || !name.isBlank());
    }
}
