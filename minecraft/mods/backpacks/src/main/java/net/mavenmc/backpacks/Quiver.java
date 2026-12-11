package net.mavenmc.backpacks;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import com.mojang.serialization.Codec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * The Quiver (modules rework M2, spec section 13): nine arrow stacks in the item ({@link DataComponents#CONTAINER}) and
 * the selected slot ({@link #SELECTED}). It works worn alone in the back slot or installed in the worn backpack's quiver
 * bay. Bows and crossbows take ammunition in this order: hands (vanilla), the selected quiver slot, the other quiver
 * slots, the inventory (vanilla).
 */
public final class Quiver {
    public static final int SIZE = ModuleItem.SIZE;

    public static final DataComponentType<Integer> SELECTED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            TrueBackpacks.id("selected_slot"),
            DataComponentType.<Integer>builder().persistent(Codec.intRange(0, SIZE - 1))
                    .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** The active quiver of a player and how to save a changed copy of it. */
    public record Ref(ItemStack quiver, Consumer<ItemStack> save) {
    }

    /** Ammunition handed out by {@link #findAmmo}, so its use can be written back into the quiver. */
    private record Pending(Ref ref, int slot, ItemStack stack) {
    }

    private static final Map<Player, Pending> PENDING = Collections.synchronizedMap(new WeakHashMap<>());

    private Quiver() {
    }

    public static QuiverItem item() {
        return ITEM;
    }

    private static QuiverItem ITEM;

    static void register() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id("quiver"));
        ITEM = Registry.register(BuiltInRegistries.ITEM, key, new QuiverItem(new Item.Properties()
                .stacksTo(1)
                .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                .component(SELECTED, 0)
                // The contents are shown like a bundle (ModuleTooltip), not as vanilla's text lines.
                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true))
                .setId(key)));
    }

    /** Only arrows go into a quiver. */
    public static boolean mayHold(ItemStack stack) {
        return stack.is(ItemTags.ARROWS);
    }

    public static NonNullList<ItemStack> contents(ItemStack quiver) {
        return ModuleItem.contents(quiver);
    }

    public static void store(ItemStack quiver, NonNullList<ItemStack> items) {
        ModuleItem.store(quiver, items);
    }

    public static int selected(ItemStack quiver) {
        return Math.clamp(quiver.getOrDefault(SELECTED, 0), 0, SIZE - 1);
    }

    /**
     * The quiver that works for this player: worn alone in the back slot, else installed in the worn backpack's quiver
     * bay; null if there is none. The worn quiver is changed in place, a module through its backpack.
     */
    public static Ref active(Player player) {
        ItemStack worn = BackSlot.worn(player);
        if (worn.getItem() instanceof QuiverItem) {
            return new Ref(worn, changed -> {
                var inventory = BackSlot.inventory(player);
                if (inventory != null) {
                    inventory.setItem(0, changed);
                }
            });
        }
        if (worn.getItem() instanceof BackpackItem && BackpackModule.active(worn, BackpackModule.QUIVER)) {
            return new Ref(BackpackModule.installed(worn, BackpackModule.QUIVER),
                    changed -> BackpackModule.install(worn, BackpackModule.QUIVER, changed));
        }
        return null;
    }

    /**
     * The ammunition the active quiver gives for a weapon: the chosen arrow type first, then the other slots; an empty
     * stack if none fits. The weapon shrinks the returned stack; {@link #afterAmmoUse} writes that back.
     */
    public static ItemStack findAmmo(Player player, Predicate<ItemStack> supported) {
        Ref ref = active(player);
        if (ref == null) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> items = contents(ref.quiver());
        int first = selected(ref.quiver());
        // The wheel shows one segment per arrow type: the chosen type comes first, taken from its last stack so the
        // chosen slot (and with it the choice) lasts as long as there are arrows of that type.
        ItemStack chosen = items.get(first);
        if (!chosen.isEmpty() && supported.test(chosen)) {
            for (int slot = SIZE - 1; slot >= 0; slot--) {
                ItemStack stack = items.get(slot);
                if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, chosen)) {
                    PENDING.put(player, new Pending(ref, slot, stack));
                    return stack;
                }
            }
        }
        for (int i = 0; i < SIZE; i++) {
            int slot = (first + i) % SIZE;
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty() && supported.test(stack)) {
                PENDING.put(player, new Pending(ref, slot, stack));
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Writes used ammunition back into the quiver it came from (after the weapon took its share). */
    public static void afterAmmoUse(Player player, ItemStack ammo) {
        Pending pending = PENDING.get(player);
        if (pending == null || pending.stack() != ammo) {
            return;
        }
        PENDING.remove(player);
        ItemStack quiver = pending.ref().quiver();
        NonNullList<ItemStack> items = contents(quiver);
        items.set(pending.slot(), ammo.isEmpty() ? ItemStack.EMPTY : ammo.copy());
        store(quiver, items);
        pending.ref().save().accept(quiver);
    }

    /** Arrows in the quiver. */
    public static int count(ItemStack quiver) {
        return ModuleItem.count(quiver);
    }

    /** Puts as many of {@code arrows} into the quiver as fit, like a bundle; returns how many went in. */
    public static int insert(ItemStack quiver, ItemStack arrows) {
        return ModuleItem.insert(quiver, arrows);
    }

    /**
     * Picked-up arrows go straight into the active quiver if it already holds that arrow type (owner 2026-12-11; no
     * magnet needed): first onto those stacks, then into free slots. Shrinks {@code arrows}; returns how many went in.
     */
    public static int pickUp(Player player, ItemStack arrows) {
        if (arrows.isEmpty() || !mayHold(arrows)) {
            return 0;
        }
        Ref ref = active(player);
        if (ref == null) {
            return 0;
        }
        boolean held = false;
        for (ItemStack stack : contents(ref.quiver())) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, arrows)) {
                held = true;
                break;
            }
        }
        if (!held) {
            return 0;
        }
        int moved = ModuleItem.insert(ref.quiver(), arrows);
        if (moved > 0) {
            ref.save().accept(ref.quiver());
        }
        return moved;
    }

    /** Like {@link #pickUp}, but only all or nothing (a shot arrow lying on the ground is picked up whole). */
    public static boolean pickUpWhole(Player player, ItemStack arrows) {
        Ref ref = active(player);
        if (ref == null || arrows.isEmpty() || ModuleItem.insert(ref.quiver().copy(), arrows.copy()) < arrows.getCount()) {
            return false;
        }
        return pickUp(player, arrows.copy()) == arrows.getCount();
    }

    /** Chooses the arrow type: the slot the bow uses first (from the quiver wheel). False without a quiver. */
    public static boolean select(Player player, int slot) {
        Ref ref = active(player);
        if (ref == null || slot < 0 || slot >= SIZE) {
            return false;
        }
        ref.quiver().set(SELECTED, slot);
        ref.save().accept(ref.quiver());
        return true;
    }
}
