package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.stacking.StackSizes;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Mixin justification: hoppers fill the brewing stand up to the item's stack size; with stacked potions they could put
 * 16 bottles into one slot and brew them all at once. The stand keeps taking one potion per slot, as in vanilla.
 * Adds the per-item limit of {@link Container}; Fabric API has no hook for it.
 */
@Mixin(BrewingStandBlockEntity.class)
public abstract class BrewingStandBlockEntityMixin implements Container {
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return StackSizes.isPotion(stack.getItem()) ? 1 : Container.super.getMaxStackSize(stack);
    }
}
