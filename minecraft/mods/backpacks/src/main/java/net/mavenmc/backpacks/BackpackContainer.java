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
    private final ItemStack backpack;

    public BackpackContainer(ItemStack backpack) {
        super(BackpackSlots.MAX);
        this.backpack = backpack;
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
    public int augments() {
        return BackpackAugment.bits(backpack);
    }

    @Override
    public void setAugments(int bits) {
        backpack.set(BackpackAugment.Components.AUGMENTS, bits);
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
