package net.mavenmc.backpacks;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;

/**
 * Slot progression (rework 2.0, owner decision 2026-12-08): every backpack has {@link #MAX} slot positions, starts
 * with {@link #START} unlocked and unlocks the rest one by one, in order, for experience levels. A slot in row 2 costs
 * 1 level, row 3 costs 2, … row 6 costs 5 (135 levels for all). The unlocked count belongs to the backpack item.
 */
public final class BackpackSlots {
    public static final int COLUMNS = 9;
    public static final int ROWS = 6;
    public static final int MAX = COLUMNS * ROWS;
    public static final int START = COLUMNS;

    private BackpackSlots() {
    }

    static void register() {
        Components.register();
    }

    /** Registry holder, kept apart so the pure slot maths can be unit-tested without a bootstrapped registry. */
    public static final class Components {
        /** Number of unlocked slots of a backpack item. */
        public static final DataComponentType<Integer> UNLOCKED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                TrueBackpacks.id("unlocked_slots"),
                DataComponentType.<Integer>builder().persistent(Codec.intRange(START, MAX))
                        .networkSynchronized(ByteBufCodecs.VAR_INT).build());

        private Components() {
        }

        static void register() {
            // Class loading registers the component type.
            BackpackAugment.Components.register();
        }
    }

    /** Unlocked slots of a backpack item. */
    public static int unlocked(ItemStack backpack) {
        return Math.clamp(backpack.getOrDefault(Components.UNLOCKED, START), START, MAX);
    }

    /** Experience levels the next slot costs when {@code unlocked} slots are open, or -1 if all are open. */
    public static int costOfNext(int unlocked) {
        if (unlocked >= MAX) {
            return -1;
        }
        return Math.max(1, unlocked / COLUMNS);
    }

    /** Total levels to unlock every slot (for docs and tests). */
    public static int totalCost() {
        int sum = 0;
        for (int n = START; n < MAX; n++) {
            sum += costOfNext(n);
        }
        return sum;
    }
}
