package net.mavenmc.backpacks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The open contents of one backpack item ({@link BackpackSlots#MAX} positions); every change is written straight back
 * into the item. Only unlocked slots take items.
 */
public final class BackpackContainer extends SimpleContainer implements BackpackMenu.Storage {
    private ItemStack backpack;
    /** Puts a replacement stack where the backpack is (hand or back slot); null if the design can't change here. */
    private final java.util.function.Consumer<ItemStack> replacer;

    public BackpackContainer(ItemStack backpack) {
        this(backpack, null);
    }

    public BackpackContainer(ItemStack backpack, java.util.function.Consumer<ItemStack> replacer) {
        super(BackpackSlots.MAX);
        this.backpack = backpack;
        this.replacer = replacer;
        backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
    }

    /** The backpack item behind this container (changes when the design changes). */
    public ItemStack backpack() {
        return backpack;
    }

    @Override
    public BackpackDesign design() {
        return backpack.getItem() instanceof BackpackItem item ? item.design() : BackpackDesign.LEATHER;
    }

    @Override
    public boolean setDesignPossible() {
        return replacer != null;
    }

    @Override
    public boolean setDesign(BackpackDesign design) {
        if (replacer == null || design == design()) {
            return false;
        }
        ItemStack changed = backpack.transmuteCopy(BackpackItems.get(design));
        backpack = changed;
        replacer.accept(changed);
        return true;
    }

    /** Reads the contents again after something else changed the backpack item (the magnet while the menu is open). */
    public void reload() {
        for (int i = 0; i < getContainerSize(); i++) {
            getItems().set(i, ItemStack.EMPTY);
        }
        backpack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
    }

    @Override
    public void setChanged() {
        super.setChanged();
        backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < unlocked() && BackpackRules.mayStore(stack);
    }

    @Override
    public int unlocked() {
        return BackpackSlots.unlocked(backpack);
    }

    @Override
    public void setUnlocked(int unlocked) {
        backpack.set(BackpackSlots.Components.UNLOCKED, unlocked);
    }

    @Override
    public ItemStack moduleHolder() {
        return backpack;
    }

    @Override
    public void setName(Component name) {
        if (name == null) {
            backpack.remove(DataComponents.CUSTOM_NAME);
        } else {
            backpack.set(DataComponents.CUSTOM_NAME, name);
        }
    }
}
