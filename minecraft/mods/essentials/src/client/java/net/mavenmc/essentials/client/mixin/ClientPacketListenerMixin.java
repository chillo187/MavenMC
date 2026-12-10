package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.marker.NewItemMarks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: this packet is the only sign on the client that an item was picked up (and not moved, crafted or
 * given). Fabric has no event for it. Read at the start, before the game removes the item entity.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void trueEssentials$pickedUp(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        // The method first runs on the network thread, which only hands the packet over.
        if (minecraft.isSameThread() && minecraft.player != null && minecraft.level != null
                && packet.getPlayerId() == minecraft.player.getId()
                && minecraft.level.getEntity(packet.getItemId()) instanceof ItemEntity item) {
            NewItemMarks.pickedUp(minecraft.player, item.getItem());
        }
    }
}
