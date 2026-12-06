package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.WornBackpackContainer;
import net.mavenmc.backpacks.WornBackpackSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: the side panel with the worn backpack's slots must be part of the player's own inventory menu
 * (owner decision 2026-12-05: panel attached to the inventory), and Fabric API has no hook to add slots to it.
 * Both client and server add the same slots in the same order, so slot ids match.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void trueBackpacks$addPanelSlots(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        WornBackpackContainer backpack = new WornBackpackContainer(owner);
        AbstractContainerMenuInvoker menu = (AbstractContainerMenuInvoker) this;
        for (int i = 0; i < WornBackpackContainer.MAX_SLOTS; i++) {
            menu.trueBackpacks$addSlot(new WornBackpackSlot(backpack, i));
        }
    }

    /** Shift-click on a panel slot moves the item into the inventory (main rows and hotbar). */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void trueBackpacks$quickMoveFromPanel(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        InventoryMenu menu = (InventoryMenu) (Object) this;
        if (index < 0 || index >= menu.slots.size() || !(menu.slots.get(index) instanceof WornBackpackSlot slot)) {
            return;
        }
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.isActive()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack original = stack.copy();
        if (!((AbstractContainerMenuInvoker) this).trueBackpacks$moveItemStackTo(stack, InventoryMenu.INV_SLOT_START,
                InventoryMenu.USE_ROW_SLOT_END, false)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        cir.setReturnValue(original);
    }
}
