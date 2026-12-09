package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.perspective.client.ShoulderCamera;
import net.mavenmc.perspective.client.Views;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F5 order, the crosshair's target and facing it before an attack or use. Mixin justification: Fabric API has no event
 * for the perspective key, for the crosshair pick or for the attack key before it is handled. Priority 500 (applied
 * before the default 1000): True Combat handles attack and use at the same place and reads the player's direction, so
 * the player must face the target first.
 */
@Mixin(value = Minecraft.class, priority = 500)
abstract class MinecraftMixin {
    @WrapOperation(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/CameraType;cycle()Lnet/minecraft/client/CameraType;"))
    private CameraType truePerspective$nextView(CameraType current, Operation<CameraType> original) {
        return Views.next();
    }

    @WrapOperation(method = "pick(F)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;raycastHitResult(FLnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult truePerspective$pick(LocalPlayer player, float partialTick, Entity cameraEntity, Operation<HitResult> original) {
        if (!ShoulderCamera.active()) {
            return original.call(player, partialTick, cameraEntity);
        }
        return ShoulderCamera.pick(player, partialTick, () -> original.call(player, partialTick, cameraEntity));
    }

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void truePerspective$faceAttack(CallbackInfoReturnable<Boolean> info) {
        truePerspective$faceTarget();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void truePerspective$faceUse(CallbackInfo info) {
        truePerspective$faceTarget();
    }

    private static void truePerspective$faceTarget() {
        if (ShoulderCamera.active()) {
            ShoulderCamera.faceTarget(Minecraft.getInstance().player);
        }
    }
}
