package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackInventory;
import net.minecraft.core.Holder;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: a recipe book click should also move ingredients out of the worn backpack (owner decision
 * 2026-12-06). Vanilla only searches the inventory; this runs only when that search found nothing for a grid slot,
 * so inventory items are still used first. Fabric API has no recipe placement hook.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
    @Shadow
    @Final
    private Inventory inventory;

    @Inject(method = "moveItemToGrid", at = @At("RETURN"), cancellable = true)
    private void trueBackpacks$takeFromBackpack(Slot slot, Holder<Item> item, int count, CallbackInfoReturnable<Integer> cir) {
        // Vanilla returns ITEM_NOT_FOUND (-1) when the inventory has no matching stack.
        if (cir.getReturnValueI() != -1) {
            return;
        }
        ItemStack taken = BackpackInventory.takeForCrafting(inventory.player, item, slot.getItem(), count);
        if (taken.isEmpty()) {
            return;
        }
        if (slot.getItem().isEmpty()) {
            slot.set(taken);
        } else {
            slot.getItem().grow(taken.getCount());
        }
        cir.setReturnValue(count - taken.getCount());
    }
}
