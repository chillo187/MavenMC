package net.mavenmc.timber.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TreeScannerTest {
    /** Tiny block world: logs, natural leaves (with computed vanilla distance) and "other" blocks. */
    static class FakeWorld implements TreeView {
        private final Map<Tree.Pos, Kind> blocks = new HashMap<>();

        FakeWorld log(int x, int y, int z) {
            blocks.put(new Tree.Pos(x, y, z), Kind.LOG);
            return this;
        }

        FakeWorld other(int x, int y, int z) {
            blocks.put(new Tree.Pos(x, y, z), Kind.OTHER);
            return this;
        }

        FakeWorld leaves(int x, int y, int z) {
            blocks.putIfAbsent(new Tree.Pos(x, y, z), Kind.NATURAL_LEAVES);
            return this;
        }

        /** Oak-like tree: trunk of {@code height} logs at (x, y, z), leaf ball around the top. */
        FakeWorld oak(int x, int y, int z, int height) {
            for (int i = 0; i < height; i++) {
                log(x, y + i, z);
            }
            int top = y + height - 1;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        leaves(x + dx, top + dy, z + dz);
                    }
                }
            }
            return this;
        }

        @Override
        public Kind kind(int x, int y, int z) {
            return blocks.getOrDefault(new Tree.Pos(x, y, z), Kind.OTHER);
        }

        /** Vanilla-like distance: 6-neighbour steps through leaves to the nearest log, max 7. */
        @Override
        public int leafDistance(int x, int y, int z) {
            Map<Tree.Pos, Integer> dist = new HashMap<>();
            java.util.ArrayDeque<Tree.Pos> queue = new java.util.ArrayDeque<>();
            Tree.Pos origin = new Tree.Pos(x, y, z);
            dist.put(origin, 0);
            queue.add(origin);
            int[][] faces = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
            while (!queue.isEmpty()) {
                Tree.Pos p = queue.poll();
                int d = dist.get(p);
                if (d >= 7) {
                    continue;
                }
                for (int[] f : faces) {
                    Tree.Pos n = new Tree.Pos(p.x() + f[0], p.y() + f[1], p.z() + f[2]);
                    if (dist.containsKey(n)) {
                        continue;
                    }
                    Kind k = kind(n.x(), n.y(), n.z());
                    if (k == Kind.LOG) {
                        return d + 1;
                    }
                    if (k == Kind.NATURAL_LEAVES) {
                        dist.put(n, d + 1);
                        queue.add(n);
                    }
                }
            }
            return 7;
        }
    }

    private final TreeScanner scanner = new TreeScanner(256);

    @Test
    void oakIsFoundWithAllLogsAboveTheChoppedOne() {
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 5);

        Tree tree = scanner.scan(world, new Tree.Pos(0, 0, 0)).orElseThrow();

        assertEquals(4, tree.logs().size());
        assertEquals(4, tree.logs().getFirst().y(), "highest log first");
        assertTrue(tree.leaves().size() > 30);
    }

    @Test
    void choppingMidTrunkLeavesTheStump() {
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 6);

        Tree tree = scanner.scan(world, new Tree.Pos(0, 2, 0)).orElseThrow();

        assertEquals(3, tree.logs().size(), "logs at y=3..5");
        assertTrue(tree.logs().stream().allMatch(p -> p.y() > 2));
    }

    @Test
    void logsWithoutLeavesAreNotATree() {
        FakeWorld world = new FakeWorld();
        for (int y = 0; y < 4; y++) {
            world.log(0, y, 0).log(3, y, 0); // wooden building posts
        }

        assertTrue(scanner.scan(world, new Tree.Pos(0, 0, 0)).isEmpty());
    }

    @Test
    void placedLogsStopTheScan() {
        // A cabin wall (player-placed logs = OTHER) touching the tree is not felled.
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 5).other(1, 1, 0).other(2, 1, 0);

        Tree tree = scanner.scan(world, new Tree.Pos(0, 0, 0)).orElseThrow();

        assertFalse(tree.logs().contains(new Tree.Pos(1, 1, 0)));
    }

    @Test
    void neighbouringTreeKeepsItsLogsAndMostLeaves() {
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 5).oak(5, 0, 0, 5);

        Tree tree = scanner.scan(world, new Tree.Pos(0, 0, 0)).orElseThrow();

        assertTrue(tree.logs().stream().allMatch(p -> p.x() == 0));
        assertTrue(tree.leaves().stream().noneMatch(p -> p.x() >= 4), "leaves next to the other trunk stay");
    }

    @Test
    void giantTwoByTwoTreeIsFound() {
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 8).oak(1, 0, 0, 8).oak(0, 0, 1, 8).oak(1, 0, 1, 8);

        Optional<Tree> tree = scanner.scan(world, new Tree.Pos(0, 0, 0));

        assertEquals(31, tree.orElseThrow().logs().size(), "4 x 8 logs minus the chopped one");
    }

    @Test
    void freshlyGrownLeavesWithoutUpdatedDistanceAreAccepted() {
        // Leaves that still report the maximum distance (not yet ticked) must not hide the tree.
        FakeWorld world = new FakeWorld() {
            @Override
            public int leafDistance(int x, int y, int z) {
                return 7;
            }
        }.oak(0, 0, 0, 5);

        assertTrue(scanner.scan(world, new Tree.Pos(0, 0, 0)).isPresent());
    }

    @Test
    void knownTreeIsFoundWithoutLeaves() {
        FakeWorld world = new FakeWorld().log(0, 0, 0).log(0, 1, 0).log(0, 2, 0);

        assertTrue(scanner.scan(world, new Tree.Pos(0, 0, 0)).isEmpty());
        assertEquals(2, scanner.scan(world, new Tree.Pos(0, 0, 0), false).orElseThrow().logs().size());
    }

    @Test
    void crossSectionCountsTheTrunkAtTheChoppedHeight() {
        FakeWorld single = new FakeWorld().oak(0, 0, 0, 5);
        FakeWorld giant = new FakeWorld().oak(0, 0, 0, 8).oak(1, 0, 0, 8).oak(0, 0, 1, 8).oak(1, 0, 1, 8);

        assertEquals(1, TreeScanner.crossSection(single, new Tree.Pos(0, 0, 0), 16));
        assertEquals(4, TreeScanner.crossSection(giant, new Tree.Pos(1, 0, 1), 16));
        assertEquals(2, TreeScanner.crossSection(giant, new Tree.Pos(1, 0, 1), 2), "limit applies");
    }

    @Test
    void treesAboveTheLimitAreNotFelled() {
        FakeWorld world = new FakeWorld().oak(0, 0, 0, 20);

        assertTrue(new TreeScanner(10).scan(world, new Tree.Pos(0, 0, 0)).isEmpty());
        assertTrue(new TreeScanner(20).scan(world, new Tree.Pos(0, 0, 0)).isPresent());
    }
}
