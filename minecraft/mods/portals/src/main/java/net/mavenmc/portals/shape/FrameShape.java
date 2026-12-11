package net.mavenmc.portals.shape;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * Free portal shapes (TP3): the inside of a closed frame of any form in one plane (upright or lying). A flood fill over the four
 * neighbours in the plane collects the inside blocks; it fails as soon as it touches a block that is neither inside nor
 * frame, or grows past the size limit (an open frame leaks into the surroundings and hits the limit or a wrong block).
 * Corners are not needed, as in vanilla.
 *
 * <p>Taken from Custom Nether Portals' shape detector and improved: frame blocks come from the settings instead of
 * obsidian only, the size limit is a setting, and the same detector checks lit portals after a block change, so a
 * portal of any shape survives neighbour updates that vanilla's rectangle check would reject.
 */
public final class FrameShape {
    /**
     * The plane of a portal, named like the vanilla portal block's {@code axis}: X spans x and y, Z spans z and y; Y is a
     * lying portal (spans x and z).
     */
    public enum Axis { X, Z, Y }

    /** What a block means for the shape. */
    public enum Kind { INSIDE, FRAME, OTHER }

    /** Classifies the block at a position. */
    @FunctionalInterface
    public interface Classifier {
        Kind at(int x, int y, int z);
    }

    private FrameShape() {
    }

    private static int[][] directions(Axis axis) {
        return switch (axis) {
            case X -> new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
            case Z -> new int[][] {{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
            case Y -> new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        };
    }

    /**
     * Quick check before {@link #detect}: looking straight along each of the four directions of the plane, a frame block
     * must come within {@code maxDistance} blocks with only inside blocks before it. Costs at most four short lines of
     * block reads, so fire that is not inside a frame (e.g. a forest fire) is rejected cheaply.
     */
    public static boolean framedInAllDirections(Classifier classifier, int x, int y, int z, Axis axis, int maxDistance) {
        for (int[] d : directions(axis)) {
            boolean framed = false;
            for (int i = 1; i <= maxDistance && !framed; i++) {
                Kind kind = classifier.at(x + d[0] * i, y + d[1] * i, z + d[2] * i);
                if (kind == Kind.OTHER) {
                    return false;
                }
                framed = kind == Kind.FRAME;
            }
            if (!framed) {
                return false;
            }
        }
        return true;
    }

    /** The inside blocks (packed positions) of the closed frame around the start block, or empty if there is none. */
    public static Optional<LongOpenHashSet> detect(Classifier classifier, int startX, int startY, int startZ, Axis axis, int maxBlocks) {
        if (classifier.at(startX, startY, startZ) != Kind.INSIDE) {
            return Optional.empty();
        }
        int[][] directions = directions(axis);
        LongOpenHashSet inside = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long start = BlockPos.asLong(startX, startY, startZ);
        inside.add(start);
        queue.enqueue(start);
        while (!queue.isEmpty()) {
            long pos = queue.dequeueLong();
            int x = BlockPos.getX(pos);
            int y = BlockPos.getY(pos);
            int z = BlockPos.getZ(pos);
            for (int[] d : directions) {
                int nx = x + d[0];
                int ny = y + d[1];
                int nz = z + d[2];
                long next = BlockPos.asLong(nx, ny, nz);
                if (inside.contains(next)) {
                    continue;
                }
                switch (classifier.at(nx, ny, nz)) {
                    case FRAME -> {
                    }
                    case OTHER -> {
                        return Optional.empty();
                    }
                    case INSIDE -> {
                        if (inside.size() >= maxBlocks) {
                            return Optional.empty();
                        }
                        inside.add(next);
                        queue.enqueue(next);
                    }
                }
            }
        }
        return Optional.of(inside);
    }
}
