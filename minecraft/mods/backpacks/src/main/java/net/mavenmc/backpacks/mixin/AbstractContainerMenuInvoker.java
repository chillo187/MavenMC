package net.mavenmc.backpacks.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Access to the protected slot helpers of menus, used to add the side panel slots to the player inventory menu. */
@Mixin(AbstractContainerMenu.class)
public interface AbstractContainerMenuInvoker {
    @Invoker("addSlot")
    Slot trueBackpacks$addSlot(Slot slot);

    @Invoker("moveItemStackTo")
    boolean trueBackpacks$moveItemStackTo(ItemStack stack, int start, int end, boolean backwards);
}
