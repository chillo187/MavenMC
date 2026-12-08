package net.mavenmc.backpacks;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;

/**
 * The three fixed augments (rework R3, owner decision 2026-12-08): bay 1 Magnet, bay 2 Tool belt, bay 3 Quiver. Each is
 * unlocked once for {@link #COST} levels and can then be switched on and off; they work while the backpack is worn.
 * State per backpack item: bits 0–2 unlocked, bits 3–5 switched on.
 */
public enum BackpackAugment {
    MAGNET("magnet"),
    TOOL_BELT("tool_belt"),
    QUIVER("quiver");

    /** Levels to unlock one augment. */
    public static final int COST = 30;

    private final String id;

    BackpackAugment(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Bay index 0..2. */
    public int bay() {
        return ordinal();
    }

    public static boolean unlocked(int bits, BackpackAugment augment) {
        return (bits & (1 << augment.bay())) != 0;
    }

    public static boolean enabled(int bits, BackpackAugment augment) {
        return unlocked(bits, augment) && (bits & (1 << (augment.bay() + 3))) != 0;
    }

    /** Bits after unlocking (unlocked augments start switched on). */
    public static int unlock(int bits, BackpackAugment augment) {
        return bits | (1 << augment.bay()) | (1 << (augment.bay() + 3));
    }

    public static int toggle(int bits, BackpackAugment augment) {
        return unlocked(bits, augment) ? bits ^ (1 << (augment.bay() + 3)) : bits;
    }

    /** Augment state of a backpack item. */
    public static int bits(ItemStack backpack) {
        return backpack.getOrDefault(Components.AUGMENTS, 0);
    }

    /** Whether the augment is unlocked and switched on in this backpack. */
    public static boolean active(ItemStack backpack, BackpackAugment augment) {
        return !backpack.isEmpty() && enabled(bits(backpack), augment);
    }

    /** Registry holder, apart from the pure bit logic (unit-testable without a registry). */
    public static final class Components {
        public static final DataComponentType<Integer> AUGMENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                TrueBackpacks.id("augments"),
                DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 63))
                        .networkSynchronized(ByteBufCodecs.VAR_INT).build());

        private Components() {
        }

        static void register() {
            // Class loading registers the component type.
        }
    }
}
