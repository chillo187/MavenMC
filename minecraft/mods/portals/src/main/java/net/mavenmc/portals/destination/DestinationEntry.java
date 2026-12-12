package net.mavenmc.portals.destination;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.mavenmc.portals.link.PortalBox;

/**
 * A portal with a place or network destination (TP5a/TP6a): its dimension, box, anchor block, the mode, the place
 * ({@link DestinationMode#POSITION}) or the hub's target list ({@link DestinationMode#NETWORK}).
 */
public record DestinationEntry(String dimension, PortalBox box, long anchor, int mode, Optional<Target> place, List<Target> targets) {
    public static final int MAX_TARGETS = 32;

    public static final Codec<DestinationEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(DestinationEntry::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(DestinationEntry::box),
            Codec.LONG.fieldOf("anchor").forGetter(DestinationEntry::anchor),
            Codec.INT.fieldOf("mode").forGetter(DestinationEntry::mode),
            Target.CODEC.optionalFieldOf("place").forGetter(DestinationEntry::place),
            Target.CODEC.listOf().optionalFieldOf("targets", List.of()).forGetter(DestinationEntry::targets)
    ).apply(instance, DestinationEntry::new));

    public DestinationMode destinationMode() {
        return DestinationMode.of(mode);
    }
}
