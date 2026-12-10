package net.mavenmc.essentials.shulker;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The 27 slots of a box, read from and written back to the item or the ender chest. */
public final class BoxContents {
    public static final int SIZE = 27;

    private BoxContents() {
    }

    /** A copy of the contents of a shulker box item. */
    public static NonNullList<ItemStack> ofShulker(ItemStack box) {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    static NonNullList<ItemStack> read(BoxKind kind, ItemStack box, Player player) {
        if (kind == BoxKind.SHULKER) {
            return ofShulker(box);
        }
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        PlayerEnderChestContainer ender = player.getEnderChestInventory();
        for (int slot = 0; slot < SIZE && slot < ender.getContainerSize(); slot++) {
            items.set(slot, ender.getItem(slot).copy());
        }
        return items;
    }

    static void write(BoxKind kind, ItemStack box, Player player, NonNullList<ItemStack> items) {
        if (kind == BoxKind.SHULKER) {
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            return;
        }
        PlayerEnderChestContainer ender = player.getEnderChestInventory();
        for (int slot = 0; slot < SIZE && slot < ender.getContainerSize(); slot++) {
            ender.setItem(slot, items.get(slot));
        }
    }

    /** How many of the stack would fit: onto stacks of the same item first, then into empty slots. */
    public static int room(NonNullList<ItemStack> items, ItemStack stack) {
        int room = 0;
        for (ItemStack slot : items) {
            if (slot.isEmpty()) {
                room += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(slot, stack)) {
                room += Math.max(0, slot.getMaxStackSize() - slot.getCount());
            }
        }
        return room;
    }

    /** Puts up to {@code amount} of the stack in (the stack itself is unchanged); returns how many went in. */
    static int insert(NonNullList<ItemStack> items, ItemStack stack, int amount) {
        int left = Math.min(amount, stack.getCount());
        for (ItemStack slot : items) {
            if (left > 0 && !slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int added = Math.min(left, slot.getMaxStackSize() - slot.getCount());
                if (added > 0) {
                    slot.grow(added);
                    left -= added;
                }
            }
        }
        for (int i = 0; i < items.size() && left > 0; i++) {
            if (items.get(i).isEmpty()) {
                int put = Math.min(left, stack.getMaxStackSize());
                items.set(i, stack.copyWithCount(put));
                left -= put;
            }
        }
        return Math.min(amount, stack.getCount()) - left;
    }

    /** The selected slot if it holds something, otherwise the last filled one; -1 if the box is empty. */
    public static int pick(NonNullList<ItemStack> items, int selected) {
        if (selected >= 0 && selected < items.size() && !items.get(selected).isEmpty()) {
            return selected;
        }
        for (int i = items.size() - 1; i >= 0; i--) {
            if (!items.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /** How full the box is, 0 to 1: each slot counts by how full its stack is. */
    public static float fullness(Iterable<ItemStack> items) {
        float full = 0;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                full += (float) stack.getCount() / stack.getMaxStackSize();
            }
        }
        return Math.min(1, full / SIZE);
    }
}
