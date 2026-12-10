package net.mavenmc.perspective.client.mixin;

import net.mavenmc.perspective.client.Mounts;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Other players see the mount in its real direction. Mixin justification: a rider's look is sent to the server only
 * here, and the server turns the mount to it; there is no Fabric event.
 */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @ModifyArg(method = "sendChanges", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket$Rot;<init>(FFZZ)V"), index = 0)
    private float truePerspective$lookOfRider(float yaw) {
        return Mounts.yawForServer((LocalPlayer) (Object) this, yaw);
    }
}
