package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * The box around all connected portal blocks of one portal. Found by a flood fill over the six neighbours, limited to
 * {@link #MAX_BLOCKS} (the largest vanilla nether portal has 21 × 21 inner blocks), so a huge or broken structure never
 * costs more than a few hundred block reads. Only called when a player arrives through a portal.
 */
public record PortalBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public static final int MAX_BLOCKS = 21 * 21;

    public static final Codec<PortalBox> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("minX").forGetter(PortalBox::minX),
            Codec.INT.fieldOf("minY").forGetter(PortalBox::minY),
            Codec.INT.fieldOf("minZ").forGetter(PortalBox::minZ),
            Codec.INT.fieldOf("maxX").forGetter(PortalBox::maxX),
            Codec.INT.fieldOf("maxY").forGetter(PortalBox::maxY),
            Codec.INT.fieldOf("maxZ").forGetter(PortalBox::maxZ)
    ).apply(instance, PortalBox::new));

    /** Blocks this far outside the box still count as "in the portal" (a player standing at its edge). */
    public static final int MARGIN = 1;

    public PortalBox {
        if (minX > maxX || minY > maxY || minZ > maxZ) {
            throw new IllegalArgumentException("Empty portal box");
        }
    }

    /** Whether the block is inside the box or right next to it. */
    public boolean contains(int x, int y, int z) {
        return x >= minX - MARGIN && x <= maxX + MARGIN && y >= minY - MARGIN && y <= maxY + MARGIN
                && z >= minZ - MARGIN && z <= maxZ + MARGIN;
    }

    /** Whether both boxes share at least one block (the same portal). */
    public boolean overlaps(PortalBox other) {
        return minX <= other.maxX && other.minX <= maxX && minY <= other.maxY && other.minY <= maxY
                && minZ <= other.maxZ && other.minZ <= maxZ;
    }

    /** Tells whether the block at a position is a portal block. */
    @FunctionalInterface
    public interface PortalTest {
        boolean isPortal(int x, int y, int z);
    }

    private static final int[][] NEIGHBOURS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** The portal around the start block, or empty if the start block is no portal block. */
    public static Optional<PortalBox> find(PortalTest test, int startX, int startY, int startZ) {
        if (!test.isPortal(startX, startY, startZ)) {
            return Optional.empty();
        }
        int minX = startX;
        int minY = startY;
        int minZ = startZ;
        int maxX = startX;
        int maxY = startY;
        int maxZ = startZ;
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long start = BlockPos.asLong(startX, startY, startZ);
        seen.add(start);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int x = BlockPos.getX(pos);
            int y = BlockPos.getY(pos);
            int z = BlockPos.getZ(pos);
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
            for (int[] n : NEIGHBOURS) {
                int nx = x + n[0];
                int ny = y + n[1];
                int nz = z + n[2];
                long next = BlockPos.asLong(nx, ny, nz);
                if (seen.size() < MAX_BLOCKS && !seen.contains(next) && test.isPortal(nx, ny, nz)) {
                    seen.add(next);
                    queue.enqueue(next);
                }
            }
        }
        return Optional.of(new PortalBox(minX, minY, minZ, maxX, maxY, maxZ));
    }
}
