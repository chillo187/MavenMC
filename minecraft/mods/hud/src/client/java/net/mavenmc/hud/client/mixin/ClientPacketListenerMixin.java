package net.mavenmc.hud.client.mixin;

import net.mavenmc.hud.client.modules.PickupModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pick-up Notifier: reads the vanilla "item taken" packet before the game removes the picked-up entity.
 * Why a mixin: Fabric API has no client event for pick-ups; Pick Up Notifier uses the same hook. Read-only, the
 * packet is handled by the game unchanged. Spec TRUE_HUD_INSPECTOR_PICKUPS section 2.2, approved 2026-12-10.
 */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void trueHud$onTakeItem(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        // The method is first called on the network thread and then again on the game thread; only use the second.
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            PickupModule.onTake(minecraft, packet.getItemId(), packet.getPlayerId(), packet.getAmount());
        }
    }
}
