package net.mavenmc.essentials.inventory;

import java.util.Arrays;

/**
 * Plans the clicks that sort a group of slots. Works only on numbers (item kinds and counts), so it can be tested
 * without the game. The caller asks for the next slot to click, performs the click and reports what the slot and the
 * cursor hold afterwards; the planner never assumes the outcome, so changes from outside are handled as well.
 *
 * <p>First equal stacks are merged, then every stack goes to its final slot: kinds in ascending number, full stacks
 * before partial ones, empty slots last. A stack that is swapped out stays on the cursor and goes straight to its own
 * slot, so a stack needs about one click.
 */
public final class SortPlanner {
    /** Nothing left to do. */
    public static final int DONE = -1;
    /** The cursor holds a stack that fits nowhere (only after changes from outside). */
    public static final int STUCK = -2;
    private static final int EMPTY = -1;

    private final int size;
    private final int[] kinds;
    private final int[] counts;
    private final int[] slotLimits;
    private int[] kindLimits = new int[16];
    private int carriedKind = EMPTY;
    private int carriedCount;

    private final int[] targetKinds;
    private final int[] targetCounts;
    private boolean targetValid;

    public SortPlanner(int size) {
        this.size = size;
        this.kinds = new int[size];
        this.counts = new int[size];
        this.slotLimits = new int[size];
        this.targetKinds = new int[size];
        this.targetCounts = new int[size];
        Arrays.fill(kinds, EMPTY);
        Arrays.fill(slotLimits, Integer.MAX_VALUE);
    }

    /** Largest stack of a kind. */
    public void setKindLimit(int kind, int limit) {
        if (kind >= kindLimits.length) {
            kindLimits = Arrays.copyOf(kindLimits, Math.max(kind + 1, kindLimits.length * 2));
        }
        kindLimits[kind] = limit;
    }

    /** Largest stack the slot takes, whatever the item. */
    public void setSlotLimit(int slot, int limit) {
        slotLimits[slot] = limit;
    }

    /** Current content of a slot; count 0 means empty. */
    public void setSlot(int slot, int kind, int count) {
        kinds[slot] = count > 0 ? kind : EMPTY;
        counts[slot] = Math.max(count, 0);
    }

    /** Current content of the cursor; count 0 means empty. */
    public void setCarried(int kind, int count) {
        carriedKind = count > 0 ? kind : EMPTY;
        carriedCount = Math.max(count, 0);
    }

    /** Must be called when contents changed in another way than by the planned click. */
    public void invalidate() {
        targetValid = false;
    }

    /** The next slot to click, {@link #DONE} or {@link #STUCK}. */
    public int next() {
        return carriedKind == EMPTY ? nextPickup() : nextPlacement();
    }

    private int nextPickup() {
        int partial = secondPartial();
        if (partial >= 0) {
            return partial;
        }
        ensureTarget();
        for (int slot = 0; slot < size; slot++) {
            if (inPlace(slot) || targetKinds[slot] == EMPTY) {
                continue; // whatever lies in a slot that ends up empty belongs to an earlier one
            }
            if (kinds[slot] == targetKinds[slot] && counts[slot] > targetCounts[slot]) {
                return slot; // a fuller stack has to leave; clicking the partial one onto it would do nothing
            }
            for (int from = 0; from < size; from++) {
                if (from != slot && kinds[from] == targetKinds[slot] && counts[from] == targetCounts[slot]
                        && !inPlace(from)) {
                    return from;
                }
            }
        }
        return DONE;
    }

    private int nextPlacement() {
        int mergeable = mergeableSlot();
        boolean carriedPartial = carriedCount < kindLimits[carriedKind];
        if (mergeable >= 0 && carriedPartial) {
            return merge(mergeable);
        }
        if (secondPartial() < 0) {
            // Everything is merged: put the stack where it belongs, the stack lying there continues on the cursor.
            ensureTarget();
            for (int slot = 0; slot < size; slot++) {
                if (targetKinds[slot] == carriedKind && targetCounts[slot] == carriedCount && kinds[slot] != carriedKind) {
                    return slot;
                }
            }
            if (mergeable >= 0) {
                return merge(mergeable); // a full stack onto the partial one in its place: this swaps the two
            }
        }
        for (int slot = 0; slot < size; slot++) {
            if (kinds[slot] == EMPTY) {
                return slot;
            }
        }
        return STUCK;
    }

    private int merge(int slot) {
        targetValid = false;
        return slot;
    }

    /** First slot with a partial stack of the carried kind, or -1. */
    private int mergeableSlot() {
        for (int slot = 0; slot < size; slot++) {
            if (kinds[slot] == carriedKind && partial(slot)) {
                return slot;
            }
        }
        return -1;
    }

    /** A partial stack behind another partial stack of the same kind, or -1 when everything is merged. */
    private int secondPartial() {
        for (int slot = size - 1; slot > 0; slot--) {
            if (!partial(slot)) {
                continue;
            }
            for (int other = 0; other < slot; other++) {
                if (kinds[other] == kinds[slot] && partial(other)) {
                    return slot;
                }
            }
        }
        return -1;
    }

    private boolean partial(int slot) {
        return kinds[slot] != EMPTY && counts[slot] < limit(slot, kinds[slot]);
    }

    private int limit(int slot, int kind) {
        return Math.min(slotLimits[slot], kindLimits[kind]);
    }

    private boolean inPlace(int slot) {
        return kinds[slot] == targetKinds[slot] && counts[slot] == targetCounts[slot];
    }

    /** Final layout of the stacks that exist now (slots and cursor). */
    private void ensureTarget() {
        if (targetValid) {
            return;
        }
        long[] stacks = new long[size + 1];
        int amount = 0;
        for (int slot = 0; slot < size; slot++) {
            if (kinds[slot] != EMPTY) {
                stacks[amount++] = key(kinds[slot], counts[slot]);
            }
        }
        if (carriedKind != EMPTY) {
            stacks[amount++] = key(carriedKind, carriedCount);
        }
        Arrays.sort(stacks, 0, amount);
        for (int slot = 0; slot < size; slot++) {
            targetKinds[slot] = slot < amount ? (int) (stacks[slot] >> 32) : EMPTY;
            targetCounts[slot] = slot < amount ? Integer.MAX_VALUE - (int) stacks[slot] : 0;
        }
        targetValid = true;
    }

    /** Sort key: kind ascending, then count descending. */
    private static long key(int kind, int count) {
        return (long) kind << 32 | Integer.MAX_VALUE - count;
    }
}
