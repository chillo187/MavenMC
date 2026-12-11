package net.mavenmc.portals.link;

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
