package net.mavenmc.essentials.inventory;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Finds the two sides of a menu: the storage slots of the open container and the player inventory. Used by both sides. */
public final class MenuSlots {
    /** Smallest unknown container that counts as storage; machines have fewer slots (hoppers are known). */
    private static final int MIN_STORAGE_SLOTS = 9;

    /** Player inventory indexes: 0..8 hotbar, 9..35 main inventory, then armor and off-hand. */
    private static final int HOTBAR_SIZE = 9;
    private static final int INVENTORY_SIZE = 36;

    private MenuSlots() {
    }

    /** Main inventory slots (and the hotbar behind them) that can be rearranged; never armor, off-hand or crafting. */
    public static List<Slot> player(AbstractContainerMenu menu, Player player, boolean includeHotbar) {
        List<Slot> main = new ArrayList<>(36);
        List<Slot> hotbar = new ArrayList<>(9);
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory()) {
                int index = slot.getContainerSlot();
                if (index >= 0 && index < HOTBAR_SIZE) {
                    hotbar.add(slot);
                } else if (index >= HOTBAR_SIZE && index < INVENTORY_SIZE) {
                    main.add(slot);
                }
            }
        }
        if (includeHotbar) {
            main.addAll(hotbar);
        }
        return movable(main, player);
    }

    /** The hotbar slots of the menu that can be rearranged. */
    public static List<Slot> hotbar(AbstractContainerMenu menu, Player player) {
        List<Slot> hotbar = new ArrayList<>(player(menu, player, true));
        hotbar.removeIf(slot -> slot.getContainerSlot() >= HOTBAR_SIZE);
        return hotbar;
    }

    /** The slot where the stack should go: an unfinished stack of the same item first, then an empty slot, or null. */
    public static Slot roomFor(List<Slot> slots, ItemStack stack) {
        Slot empty = null;
        for (Slot slot : slots) {
            ItemStack present = slot.getItem();
            if (present.isEmpty()) {
                if (empty == null && slot.mayPlace(stack)) {
                    empty = slot;
                }
            } else if (ItemStack.isSameItemSameComponents(present, stack)
                    && present.getCount() < slot.getMaxStackSize(present) && slot.mayPlace(stack)) {
                return slot;
            }
        }
        return empty;
    }

    /** Storage slots of the open container, or an empty list if it is no storage (crafting table, furnace, ...). */
    public static List<Slot> container(AbstractContainerMenu menu, Player player) {
        return movable(storage(menu, player), player);
    }

    /** Whether the menu has a storage side at all. */
    public static boolean hasStorage(AbstractContainerMenu menu, Player player) {
        return !storage(menu, player).isEmpty();
    }

    private static List<Slot> storage(AbstractContainerMenu menu, Player player) {
        if (menu instanceof InventoryMenu) {
            return List.of();
        }
        Map<Container, List<Slot>> byContainer = new IdentityHashMap<>();
        List<Slot> largest = List.of();
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() || slot.container instanceof CraftingContainer || slot.isFake()) {
                continue;
            }
            List<Slot> slots = byContainer.computeIfAbsent(slot.container, c -> new ArrayList<>());
            slots.add(slot);
            if (slots.size() > largest.size()) {
                largest = slots;
            }
        }
        return largest.size() >= MIN_STORAGE_SLOTS || menu instanceof HopperMenu ? largest : List.of();
    }

    /**
     * Slots whose item may be taken out and that accept every item of the group. Locked slots (e.g. of True Backpacks)
     * drop out here, so they keep their item and place.
     */
    private static List<Slot> movable(List<Slot> slots, Player player) {
        List<Slot> candidates = new ArrayList<>(slots.size());
        List<ItemStack> kinds = new ArrayList<>();
        for (Slot slot : slots) {
            if (!slot.isActive() || slot.isFake() || slot.hasItem() && !slot.mayPickup(player)) {
                continue;
            }
            candidates.add(slot);
            if (slot.hasItem() && !containsKind(kinds, slot.getItem())) {
                kinds.add(slot.getItem());
            }
        }
        candidates.removeIf(slot -> {
            for (ItemStack kind : kinds) {
                if (!slot.mayPlace(kind)) {
                    return true;
                }
            }
            return false;
        });
        return candidates;
    }

    /**
     * Menu slots to shift-click for a transfer.
     *
     * @param fromPlayer   from the player inventory into the container, otherwise the other way round
     * @param matchingOnly only items that already lie on the other side
     */
    public static List<Integer> transferSources(AbstractContainerMenu menu, Player player, boolean fromPlayer,
                                                boolean includeHotbar, boolean matchingOnly) {
        List<Slot> storage = storage(menu, player);
        if (storage.isEmpty()) {
            return List.of();
        }
        // Items coming into the player inventory may match anything in it, including the hotbar.
        List<Slot> sources = fromPlayer ? player(menu, player, includeHotbar) : storage;
        List<Slot> targets = fromPlayer ? storage : player(menu, player, true);
        List<ItemStack> kinds = new ArrayList<>();
        if (matchingOnly) {
            for (Slot slot : targets) {
                if (slot.hasItem() && !containsKind(kinds, slot.getItem())) {
                    kinds.add(slot.getItem().copy());
                }
            }
        }
        List<Integer> result = new ArrayList<>();
        for (Slot slot : sources) {
            if (slot.hasItem() && slot.isActive() && slot.mayPickup(player)
                    && (!matchingOnly || containsKind(kinds, slot.getItem()))) {
                result.add(slot.index);
            }
        }
        return result;
    }

    private static boolean containsKind(List<ItemStack> kinds, ItemStack stack) {
        for (ItemStack kind : kinds) {
            if (ItemStack.isSameItemSameComponents(kind, stack)) {
                return true;
            }
        }
        return false;
    }
}
