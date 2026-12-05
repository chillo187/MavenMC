package net.mavenmc.backpacks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The open contents of one backpack item; every change is written straight back into the item. */
public final class BackpackContainer extends SimpleContainer {
    private final ItemStack backpack;

    public BackpackContainer(ItemStack backpack, int size) {
        super(size);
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
        return BackpackRules.mayStore(stack);
    }
}
