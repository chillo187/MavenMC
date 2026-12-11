package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A fixed link (TP2): the portal {@code box} in {@code dimension} always leads to the portal block {@code targetPos} in
 * {@code targetDimension}, for everything that goes through it, until the target portal is gone or an admin removes the
 * link.
 *
 * <p>Taken from Custom Portal API's link storage and improved: the portal is identified by the box of all its blocks
 * instead of one frame position, so the link matches wherever an entity steps in.
 */
public record FixedLink(String dimension, PortalBox box, String targetDimension, long targetPos) {
    public static final Codec<FixedLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dim").forGetter(FixedLink::dimension),
            PortalBox.CODEC.fieldOf("box").forGetter(FixedLink::box),
            Codec.STRING.fieldOf("targetDim").forGetter(FixedLink::targetDimension),
            Codec.LONG.fieldOf("targetPos").forGetter(FixedLink::targetPos)
    ).apply(instance, FixedLink::new));
}
