package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.mavenmc.perspective.client.ShoulderCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Direction and position of the shoulder camera. Mixin justification: Fabric API has no event to place the camera;
 * {@code alignWithEntity} is where vanilla does it. First the camera stands in the player's eye (its direction is set
 * there), then vanilla moves it back; only that move is replaced, and only in the shoulder view.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    public abstract Vec3 position();

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Options;getCameraType()Lnet/minecraft/client/CameraType;", ordinal = 0))
    private void truePerspective$direction(float partialTick, CallbackInfo info) {
        if (ShoulderCamera.active()) {
            var player = Minecraft.getInstance().player;
            setRotation(ShoulderCamera.yaw(player), ShoulderCamera.pitch(player));
        }
    }

    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0))
    private void truePerspective$position(Camera camera, float forward, float up, float right, Operation<Void> original,
                                          @Local(argsOnly = true) float partialTick) {
        if (ShoulderCamera.active()) {
            setPosition(ShoulderCamera.place(Minecraft.getInstance().player, position(), partialTick));
        } else {
            original.call(camera, forward, up, right);
        }
    }
}
