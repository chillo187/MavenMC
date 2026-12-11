package net.mavenmc.backpacks;

import com.mojang.serialization.Codec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The three module bays of a backpack (modules rework, owner decision 2026-12-10, spec section 13): bay 1 Magnet, bay 2
 * Tool belt, bay 3 Quiver. A bay is unlocked once for {@link #COST} levels; the function comes from the module item put
 * into it (Magnet – True Accessories' Universal Magnet; Tool belt and Quiver – their items). Which items fit a bay is
 * data: the item tag {@code true_backpacks:modules/<id>}. Modules work while the backpack is worn.
 *
 * <p>State per backpack item: {@link Components#BAYS} (bits 0–2: unlocked bays; the component id {@code augments} is
 * kept so bays unlocked before the rework stay unlocked) and {@link Components#MODULES} (one stack per bay).
 */
public enum BackpackModule {
    MAGNET("magnet"),
    TOOL_BELT("tool_belt"),
    QUIVER("quiver");

    /** Levels to unlock one bay (owner decision 2026-12-10: 30). */
    public static final int COST = 30;
    private static final int BAY_MASK = 0b111;

    private final String id;
    private final TagKey<Item> items;

    BackpackModule(String id) {
        this.id = id;
        this.items = TagKey.create(Registries.ITEM, TrueBackpacks.id("modules/" + id));
    }

    public String id() {
        return id;
    }

    /** Bay index 0..2. */
    public int bay() {
        return ordinal();
    }

    /** Whether the stack is a module for this bay. */
    public boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(items);
    }

    public static boolean unlocked(int bays, BackpackModule module) {
        return (bays & (1 << module.bay())) != 0;
    }

    public static int unlock(int bays, BackpackModule module) {
        return (bays | (1 << module.bay())) & BAY_MASK;
    }

    /** Unlocked bays of a backpack item (older values carried on/off bits above bit 2; they are ignored). */
    public static int bays(ItemStack backpack) {
        return backpack.getOrDefault(Components.BAYS, 0) & BAY_MASK;
    }

    public static void setBays(ItemStack backpack, int bays) {
        backpack.set(Components.BAYS, bays & BAY_MASK);
    }

    /** The module installed in a bay of a backpack item (a copy), or an empty stack. */
    public static ItemStack installed(ItemStack backpack, BackpackModule module) {
        return contents(backpack).get(module.bay()).copy();
    }

    /** Puts a module into a bay (an empty stack clears it). */
    public static void install(ItemStack backpack, BackpackModule module, ItemStack stack) {
        NonNullList<ItemStack> modules = contents(backpack);
        modules.set(module.bay(), stack.copy());
        backpack.set(Components.MODULES, ItemContainerContents.fromItems(modules));
    }

    /** Whether the module has an inventory of its own (open button beside the bay): quiver and tool belt. */
    public boolean hasInventory() {
        return this == QUIVER || this == TOOL_BELT;
    }

    /**
     * Whether the bay is unlocked, holds a module and is not switched off, so the module works (while the backpack is
     * worn). Only the magnet has an on/off button (owner 2026-12-11).
     */
    public static boolean active(ItemStack backpack, BackpackModule module) {
        return !backpack.isEmpty() && unlocked(bays(backpack), module) && !switchedOff(backpack, module)
                && !contents(backpack).get(module.bay()).isEmpty();
    }

    /** Whether the module's on/off button is off (bit per bay in {@link Components#OFF}). */
    public static boolean switchedOff(ItemStack backpack, BackpackModule module) {
        return (backpack.getOrDefault(Components.OFF, 0) & (1 << module.bay())) != 0;
    }

    /** Bits of the switched-off bays (for the menu's data slot). */
    public static int off(ItemStack backpack) {
        return backpack.getOrDefault(Components.OFF, 0) & BAY_MASK;
    }

    public static void switchOff(ItemStack backpack, BackpackModule module, boolean off) {
        int bits = backpack.getOrDefault(Components.OFF, 0);
        bits = off ? bits | (1 << module.bay()) : bits & ~(1 << module.bay());
        if (bits == 0) {
            backpack.remove(Components.OFF);
        } else {
            backpack.set(Components.OFF, bits);
        }
    }

    /** Whether a module has an on/off button beside its bay: the magnet (quiver and tool belt open instead). */
    public boolean hasSwitch() {
        return this == MAGNET;
    }

    private static NonNullList<ItemStack> contents(ItemStack backpack) {
        NonNullList<ItemStack> modules = NonNullList.withSize(3, ItemStack.EMPTY);
        backpack.getOrDefault(Components.MODULES, ItemContainerContents.EMPTY).copyInto(modules);
        return modules;
    }

    /** Registry holder, apart from the pure bit logic (unit-testable without a registry). */
    public static final class Components {
        public static final DataComponentType<Integer> BAYS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                TrueBackpacks.id("augments"),
                DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 63))
                        .networkSynchronized(ByteBufCodecs.VAR_INT).build());
        /** Bit per bay: the module's on/off button is off. */
        public static final DataComponentType<Integer> OFF = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                TrueBackpacks.id("modules_off"),
                DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 7))
                        .networkSynchronized(ByteBufCodecs.VAR_INT).build());
        public static final DataComponentType<ItemContainerContents> MODULES = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE, TrueBackpacks.id("modules"),
                DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                        .networkSynchronized(ItemContainerContents.STREAM_CODEC).build());

        private Components() {
        }

        static void register() {
            // Class loading registers the component types.
        }
    }
}
