package net.mavenmc.backpacks;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * A live view of the backpack on the player's back, used by the side panel in the player inventory. Every read
 * follows the worn backpack (contents cached until its container component changes); every write goes straight
 * back into the worn item. Without a backpack on the back it has no slots.
 */
public final class WornBackpackContainer implements Container {
    /** Slots added to the inventory menu: enough for the biggest tier. */
    public static final int MAX_SLOTS = BackpackTier.NETHERITE.slots();

    private final Player player;
    private ItemStack cachedStack = ItemStack.EMPTY;
    private ItemContainerContents cachedContents;
    private NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);

    public WornBackpackContainer(Player player) {
        this.player = player;
    }

    /** The worn backpack, or an empty stack. */
    public ItemStack backpack() {
        ItemStack worn = BackSlot.worn(player);
        return worn.getItem() instanceof BackpackItem ? worn : ItemStack.EMPTY;
    }

    private NonNullList<ItemStack> items() {
        ItemStack worn = backpack();
        ItemContainerContents contents = worn.isEmpty() ? null : worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        if (worn != cachedStack || contents != cachedContents) {
            items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
            if (contents != null) {
                contents.copyInto(items);
            }
            cachedStack = worn;
            cachedContents = contents;
        }
        return items;
    }

    private void write() {
        ItemStack worn = backpack();
        if (worn.isEmpty()) {
            return;
        }
        int size = getContainerSize();
        ItemContainerContents contents = ItemContainerContents.fromItems(items().subList(0, size));
        worn.set(DataComponents.CONTAINER, contents);
        cachedContents = contents;
    }

    @Override
    public int getContainerSize() {
        ItemStack worn = backpack();
        return worn.isEmpty() ? 0 : ((BackpackItem) worn.getItem()).tier().slots();
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items()) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot < getContainerSize() ? items().get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot >= getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = ContainerHelper.removeItem(items(), slot, amount);
        write();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (slot >= getContainerSize()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = ContainerHelper.takeItem(items(), slot);
        write();
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < getContainerSize()) {
            items().set(slot, stack);
            write();
        }
    }

    @Override
    public void setChanged() {
        write();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < getContainerSize() && BackpackRules.mayStore(stack);
    }

    @Override
    public void clearContent() {
        items().clear();
        write();
    }
}
