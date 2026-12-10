package net.mavenmc.backpacks;

import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The worn backpack as an extension of the player inventory (owner decision 2026-12-06, B6): pick block takes blocks
 * out of it and the recipe book counts and uses its items. Only the backpack on the back counts; the inventory itself
 * is always searched first. (Ammunition comes from the Quiver module since the modules rework, spec section 13.)
 */
public final class BackpackInventory {
    private BackpackInventory() {
    }

    private static ItemStack worn(Player player) {
        ItemStack worn = BackSlot.worn(player);
        return worn.getItem() instanceof BackpackItem ? worn : ItemStack.EMPTY;
    }

    private static NonNullList<ItemStack> contents(ItemStack backpack) {
        NonNullList<ItemStack> items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    private static void store(ItemStack backpack, NonNullList<ItemStack> items) {
        backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    /**
     * Pick block from the backpack: moves a stack matching {@code wanted} into a suitable hotbar slot and selects it.
     * Whatever was in that hotbar slot goes into the freed backpack slot (a backpack goes to a free inventory slot
     * instead, since backpacks cannot be nested). Returns false if nothing was moved.
     */
    public static boolean pickIntoHotbar(Player player, ItemStack wanted) {
        ItemStack backpack = worn(player);
        if (backpack.isEmpty()) {
            return false;
        }
        NonNullList<ItemStack> items = contents(backpack);
        int found = -1;
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty() && ItemStack.isSameItemSameComponents(items.get(i), wanted)) {
                found = i;
                break;
            }
        }
        if (found == -1) {
            return false;
        }
        Inventory inventory = player.getInventory();
        int hotbar = inventory.getSuitableHotbarSlot();
        ItemStack displaced = inventory.getItem(hotbar);
        if (!displaced.isEmpty() && !BackpackRules.mayStore(displaced)) {
            int free = inventory.getFreeSlot();
            if (free == -1) {
                return false;
            }
            inventory.setItem(free, displaced);
            displaced = ItemStack.EMPTY;
        }
        ItemStack picked = items.get(found);
        items.set(found, displaced);
        store(backpack, items);
        inventory.setItem(hotbar, picked);
        inventory.setSelectedSlot(hotbar);
        return true;
    }

    /** Adds the backpack contents to what the recipe book counts as available. */
    public static void account(Player player, StackedItemContents contents) {
        ItemStack backpack = worn(player);
        if (!backpack.isEmpty()) {
            backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .nonEmptyItemCopyStream()
                    .forEach(contents::accountSimpleStack);
        }
    }

    /**
     * Takes up to {@code count} items of {@code item} for a crafting grid slot that holds {@code inGrid}, with the
     * same rules as vanilla's inventory search. Returns the taken stack (possibly empty).
     */
    public static ItemStack takeForCrafting(Player player, Holder<Item> item, ItemStack inGrid, int count) {
        ItemStack backpack = worn(player);
        if (backpack.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> items = contents(backpack);
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && stack.is(item) && Inventory.isUsableForCrafting(stack)
                    && (inGrid.isEmpty() || ItemStack.isSameItemSameComponents(inGrid, stack))) {
                ItemStack taken = stack.split(count);
                store(backpack, items);
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }
}
