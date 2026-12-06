package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackInventory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the recipe book should count the items in the worn backpack as available (owner decision
 * 2026-12-06). Both the client display and the server placement collect them here; Fabric API has no hook.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Inject(method = "fillStackedContents", at = @At("TAIL"))
    private void trueBackpacks$countBackpack(StackedItemContents contents, CallbackInfo ci) {
        BackpackInventory.account(((Inventory) (Object) this).player, contents);
    }
}
