package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * One remembered way back: a player arrived in the portal {@code arrival*} (dimension and the box around its portal
 * blocks) after leaving through the portal block {@code originPos} in {@code originDimension}. Walking back through the
 * arrival portal leads to the origin portal.
 *
 * <p>Taken from NetherPortalFix (return portal per player) and improved: the arrival portal is stored as the box of all
 * its portal blocks instead of one position, so it matches wherever the player steps into a large portal.
 */
public record ReturnLink(String arrivalDimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         String originDimension, long originPos) {

    /** Steps into the arrival portal count if they are at most this many blocks outside its box. */
    public static final int MATCH_MARGIN = 1;

    public static final Codec<ReturnLink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("arrivalDim").forGetter(ReturnLink::arrivalDimension),
            Codec.INT.fieldOf("minX").forGetter(ReturnLink::minX),
            Codec.INT.fieldOf("minY").forGetter(ReturnLink::minY),
            Codec.INT.fieldOf("minZ").forGetter(ReturnLink::minZ),
            Codec.INT.fieldOf("maxX").forGetter(ReturnLink::maxX),
            Codec.INT.fieldOf("maxY").forGetter(ReturnLink::maxY),
            Codec.INT.fieldOf("maxZ").forGetter(ReturnLink::maxZ),
            Codec.STRING.fieldOf("originDim").forGetter(ReturnLink::originDimension),
            Codec.LONG.fieldOf("originPos").forGetter(ReturnLink::originPos)
    ).apply(instance, ReturnLink::new));

    public ReturnLink {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Empty arrival box");
        }
    }

    /** Whether a player at this block in this dimension is inside (or right next to) the arrival portal. */
    public boolean matchesArrival(String dimension, int x, int y, int z) {
        return arrivalDimension.equals(dimension)
                && x >= minX - MATCH_MARGIN && x <= maxX + MATCH_MARGIN
                && y >= minY - MATCH_MARGIN && y <= maxY + MATCH_MARGIN
                && z >= minZ - MATCH_MARGIN && z <= maxZ + MATCH_MARGIN;
    }

    /** Whether both links describe the same arrival portal (same dimension, overlapping boxes). */
    public boolean sameArrivalAs(ReturnLink other) {
        return arrivalDimension.equals(other.arrivalDimension)
                && minX <= other.maxX && other.minX <= maxX
                && minY <= other.maxY && other.minY <= maxY
                && minZ <= other.maxZ && other.minZ <= maxZ;
    }
}
