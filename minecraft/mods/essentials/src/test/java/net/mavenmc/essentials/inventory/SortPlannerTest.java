package net.mavenmc.essentials.inventory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Sorts simulated inventories whose slots react to clicks like vanilla menu slots. */
class SortPlannerTest {
    /** Slots and cursor with the vanilla left-click rules. */
    private static final class Inventory {
        final int[] kinds;
        final int[] counts;
        final int[] limits;
        int carriedKind;
        int carried;
        int clicks;

        Inventory(int[] kinds, int[] counts, int[] limits) {
            this.kinds = kinds;
            this.counts = counts;
            this.limits = limits;
        }

        void click(int slot) {
            clicks++;
            if (carried == 0) {
                carriedKind = kinds[slot];
                carried = counts[slot];
                counts[slot] = 0;
            } else if (counts[slot] == 0) {
                kinds[slot] = carriedKind;
                counts[slot] = carried;
                carried = 0;
            } else if (kinds[slot] == carriedKind) {
                int moved = Math.min(carried, limits[carriedKind] - counts[slot]);
                counts[slot] += moved;
                carried -= moved;
            } else {
                int kind = kinds[slot];
                int count = counts[slot];
                kinds[slot] = carriedKind;
                counts[slot] = carried;
                carriedKind = kind;
                carried = count;
            }
        }

        void sort() {
            SortPlanner planner = new SortPlanner(kinds.length);
            for (int kind = 0; kind < limits.length; kind++) {
                planner.setKindLimit(kind, limits[kind]);
            }
            for (int slot = 0; slot < kinds.length; slot++) {
                planner.setSlot(slot, kinds[slot], counts[slot]);
            }
            for (int next = planner.next(); next != SortPlanner.DONE; next = planner.next()) {
                assertTrue(next >= 0, "planner is stuck");
                assertTrue(clicks < kinds.length * 4 + 4, "too many clicks");
                click(next);
                planner.setSlot(next, kinds[next], counts[next]);
                planner.setCarried(carriedKind, carried);
            }
        }

        int[] totals() {
            int[] totals = new int[limits.length];
            for (int slot = 0; slot < kinds.length; slot++) {
                totals[kinds[slot]] += counts[slot];
            }
            totals[carriedKind] += carried;
            return totals;
        }
    }

    @Test
    void mergesAndOrders() {
        Inventory inventory = new Inventory(new int[] {1, 0, 2, 1, 0, 0}, new int[] {40, 10, 1, 40, 0, 60},
                new int[] {64, 64, 1});
        inventory.sort();
        assertArrayEquals(new int[] {64, 6, 64, 16, 1, 0}, inventory.counts);
        assertArrayEquals(new int[] {0, 0, 1, 1, 2}, Arrays.copyOf(inventory.kinds, 5));
        assertEquals(0, inventory.carried);
    }

    @Test
    void sortedInventoryNeedsNoClick() {
        Inventory inventory = new Inventory(new int[] {0, 0, 1, 0}, new int[] {64, 3, 5, 0}, new int[] {64, 64});
        inventory.sort();
        assertEquals(0, inventory.clicks);
    }

    @Test
    void partialStackInFrontOfFullOnes() {
        Inventory inventory = new Inventory(new int[] {0, 0, 0}, new int[] {5, 64, 64}, new int[] {64});
        inventory.sort();
        assertArrayEquals(new int[] {64, 64, 5}, inventory.counts);
    }

    @Test
    void randomInventoriesEndSortedWithoutLoss() {
        Random random = new Random(42);
        for (int round = 0; round < 20_000; round++) {
            int size = 1 + random.nextInt(54);
            int kindCount = 1 + random.nextInt(12);
            int[] limits = new int[kindCount];
            for (int kind = 0; kind < kindCount; kind++) {
                limits[kind] = new int[] {1, 16, 64}[random.nextInt(3)];
            }
            int[] kinds = new int[size];
            int[] counts = new int[size];
            int fill = random.nextInt(101);
            for (int slot = 0; slot < size; slot++) {
                kinds[slot] = random.nextInt(kindCount);
                boolean full = random.nextBoolean();
                counts[slot] = random.nextInt(100) >= fill ? 0 : full ? limits[kinds[slot]] : 1 + random.nextInt(limits[kinds[slot]]);
            }
            Inventory inventory = new Inventory(kinds, counts, limits);
            int[] before = inventory.totals();
            inventory.sort();

            assertEquals(0, inventory.carried, "cursor not empty");
            assertArrayEquals(before, inventory.totals(), "items lost or duplicated");
            for (int slot = 1; slot < size; slot++) {
                if (counts[slot] == 0) {
                    continue;
                }
                assertTrue(counts[slot - 1] > 0, "gap before slot " + slot);
                assertTrue(kinds[slot - 1] < kinds[slot]
                        || kinds[slot - 1] == kinds[slot] && counts[slot - 1] == limits[kinds[slot]], "wrong order");
            }
        }
    }
}
