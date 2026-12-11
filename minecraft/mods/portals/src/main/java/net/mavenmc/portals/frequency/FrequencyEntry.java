package net.mavenmc.portals.frequency;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.portals.link.PortalBox;

/**
 * A portal with a frequency (TP8b): the code, the portal's dimension and box, and the block the code was set on (used to
 * notice a destroyed portal).
 */
public record FrequencyEntry(int code, String dimension, PortalBox box, long anchor) {
    public static final int MIN = 0;
    public static final int MAX = 9999;

    public static final Codec<FrequencyEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(MIN, MAX).fieldOf("code").forGetter(FrequencyEntry::code),
            Codec.STRING.fieldOf("dimension").forGetter(FrequencyEntry::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(FrequencyEntry::box),
            Codec.LONG.fieldOf("anchor").forGetter(FrequencyEntry::anchor)
    ).apply(instance, FrequencyEntry::new));

    public boolean isPortal(String dimension, PortalBox other) {
        return this.dimension.equals(dimension) && box.overlaps(other);
    }

    /** The code as shown to players, always four digits ("0042"). */
    public static String format(int code) {
        return String.format("%04d", code);
    }
}
