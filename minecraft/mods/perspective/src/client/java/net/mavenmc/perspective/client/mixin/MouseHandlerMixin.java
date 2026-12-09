package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.perspective.client.ShoulderCamera;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The mouse also turns the shoulder camera. Mixin justification: Fabric API has no event for mouse turning; sensitivity,
 * smoothing and inversion stay vanilla's.
 */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void truePerspective$turn(LocalPlayer player, double dx, double dy, Operation<Void> original) {
        if (ShoulderCamera.active()) {
            ShoulderCamera.turn(player, dx, dy, () -> original.call(player, dx, dy));
        } else {
            original.call(player, dx, dy);
        }
    }
}
