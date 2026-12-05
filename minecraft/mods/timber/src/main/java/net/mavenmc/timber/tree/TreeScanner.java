package net.mavenmc.timber.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Finds the tree that belongs to a chopped log.
 *
 * <ul>
 *   <li>Logs: flood fill over all 26 neighbours, only at or above the chopped log and within a horizontal
 *       radius, so stumps below, buildings and other trees stay. Player-placed logs count as "other" and stop
 *       the fill.</li>
 *   <li>Leaves: breadth-first from the tree's logs through natural leaves, accepting a leaf only when its
 *       vanilla distance is not smaller than the number of steps from <em>this</em> tree – leaves of
 *       neighbouring trees are closer to their own logs and are left alone. Leaves whose distance is not
 *       updated yet (freshly grown trees report the maximum) are accepted.</li>
 *   <li>Natural-tree check: without at least {@link #MIN_LEAVES} natural leaves it is not a tree, unless the
 *       caller already knows it is one ({@code requireLeaves = false}, e.g. a tree being shifted down).</li>
 * </ul>
 */
public final class TreeScanner {
    public static final int MIN_LEAVES = 4;
    public static final int HORIZONTAL_RADIUS = 12;
    private static final int MAX_LEAF_DISTANCE = 7;
    private static final int[][] FACES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private final int maxLogs;

    /** @param maxLogs trees with more logs (including the chopped one) are not felled */
    public TreeScanner(int maxLogs) {
        this.maxLogs = maxLogs;
    }

    /**
     * Scans the tree of the log at {@code start}. The start block itself may already be broken.
     *
     * @return the tree, or empty if it is not a natural tree or too big
     */
    public Optional<Tree> scan(TreeView view, Tree.Pos start) {
        return scan(view, start, true);
    }

    /** Like {@link #scan(TreeView, Tree.Pos)}; {@code requireLeaves = false} skips the natural-tree check. */
    public Optional<Tree> scan(TreeView view, Tree.Pos start, boolean requireLeaves) {
        Set<Tree.Pos> logSet = new HashSet<>();
        logSet.add(start);
        ArrayDeque<Tree.Pos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            Tree.Pos current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Tree.Pos next = new Tree.Pos(current.x() + dx, current.y() + dy, current.z() + dz);
                        if (next.y() < start.y()
                                || Math.abs(next.x() - start.x()) > HORIZONTAL_RADIUS
                                || Math.abs(next.z() - start.z()) > HORIZONTAL_RADIUS
                                || logSet.contains(next)
                                || view.kind(next.x(), next.y(), next.z()) != TreeView.Kind.LOG) {
                            continue;
                        }
                        logSet.add(next);
                        if (logSet.size() > maxLogs) {
                            return Optional.empty();
                        }
                        queue.add(next);
                    }
                }
            }
        }

        List<Tree.Pos> leaves = new ArrayList<>();
        Set<Tree.Pos> seen = new HashSet<>(logSet);
        List<Tree.Pos> frontier = new ArrayList<>(logSet);
        for (int step = 1; step <= MAX_LEAF_DISTANCE && !frontier.isEmpty(); step++) {
            List<Tree.Pos> next = new ArrayList<>();
            for (Tree.Pos pos : frontier) {
                for (int[] face : FACES) {
                    Tree.Pos leaf = new Tree.Pos(pos.x() + face[0], pos.y() + face[1], pos.z() + face[2]);
                    if (!seen.add(leaf)) {
                        continue;
                    }
                    if (view.kind(leaf.x(), leaf.y(), leaf.z()) == TreeView.Kind.NATURAL_LEAVES
                            && view.leafDistance(leaf.x(), leaf.y(), leaf.z()) >= step) {
                        leaves.add(leaf);
                        next.add(leaf);
                    }
                }
            }
            frontier = next;
        }
        if (requireLeaves && leaves.size() < MIN_LEAVES) {
            return Optional.empty();
        }

        List<Tree.Pos> logs = logSet.stream()
                .filter(pos -> !pos.equals(start))
                .sorted(Comparator.comparingInt(Tree.Pos::y).reversed()
                        .thenComparingInt(pos -> -horizontalDistanceSq(pos, start)))
                .toList();
        return Optional.of(new Tree(logs, leaves));
    }

    private static int horizontalDistanceSq(Tree.Pos a, Tree.Pos b) {
        int dx = a.x() - b.x();
        int dz = a.z() - b.z();
        return dx * dx + dz * dz;
    }

    /**
     * Number of logs in the trunk at the height of {@code start} (horizontally connected, incl. diagonals,
     * at most {@code limit}): 1 for a normal tree, 4 for a 2x2 trunk. Used to scale the chopping time.
     */
    public static int crossSection(TreeView view, Tree.Pos start, int limit) {
        Set<Tree.Pos> found = new HashSet<>();
        found.add(start);
        ArrayDeque<Tree.Pos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty() && found.size() < limit) {
            Tree.Pos current = queue.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Tree.Pos next = new Tree.Pos(current.x() + dx, current.y(), current.z() + dz);
                    if (found.size() < limit && !found.contains(next)
                            && view.kind(next.x(), next.y(), next.z()) == TreeView.Kind.LOG) {
                        found.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return found.size();
    }
}
