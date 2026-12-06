package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackInventory;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: pick block (middle mouse button) should take a block out of the worn backpack when it is not
 * in the inventory (owner decision 2026-12-06). Pick block is handled only here on the server and Fabric API has no
 * event for it. Vanilla behaviour is unchanged when the inventory has the item or the player is in creative mode.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Inject(method = "tryPickItem", at = @At("HEAD"), cancellable = true)
    private void trueBackpacks$pickFromBackpack(ItemStack stack, CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        ServerPlayer player = self.player;
        if (!stack.isItemEnabled(player.level().enabledFeatures()) || player.hasInfiniteMaterials()
                || player.getInventory().findSlotMatchingItem(stack) != -1) {
            return;
        }
        if (BackpackInventory.pickIntoHotbar(player, stack)) {
            self.send(new ClientboundSetHeldSlotPacket(player.getInventory().getSelectedSlot()));
            player.inventoryMenu.broadcastChanges();
            ci.cancel();
        }
    }
}
