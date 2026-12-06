package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.SlotIndices;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: Trinkets rebuilds its own slots in the player inventory menu (removes and re-adds them), which
 * shifts the side panel slots behind them without updating their slot ids. Before the menu is synced or clicked, the
 * ids are set to the list positions again, the same on client and server.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void trueBackpacks$reindexBeforeSync(CallbackInfo ci) {
        if ((Object) this instanceof InventoryMenu menu) {
            SlotIndices.fix(menu);
        }
    }

    @Inject(method = "clicked", at = @At("HEAD"))
    private void trueBackpacks$reindexBeforeClick(int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        if ((Object) this instanceof InventoryMenu menu) {
            SlotIndices.fix(menu);
        }
    }
}
