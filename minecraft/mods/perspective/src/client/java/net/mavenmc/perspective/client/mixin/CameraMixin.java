package net.mavenmc.perspective.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.mavenmc.perspective.client.Flight;
import net.mavenmc.perspective.client.Mounts;
import net.mavenmc.perspective.client.OwnCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Direction and position of our camera. Mixin justification: Fabric API has no event to place the camera;
 * {@code alignWithEntity} is where vanilla does it. First the camera stands in the player's eye (its direction is set
 * there), then vanilla moves it back; only that move is replaced, and only in our views. The roll of the elytra flight is added where
 * vanilla sets the direction.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    public abstract Vec3 position();

    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void truePerspective$steerFlight(float partialTick, CallbackInfo info) {
        Flight.frame();
        Mounts.frame(partialTick);
    }

    /** Vanilla builds the rotation from yaw, pitch and a constant roll of 0. */
    @ModifyArg(method = "setRotation", at = @At(value = "INVOKE",
            target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;"), index = 2)
    private float truePerspective$roll(float none) {
        return none - (float) Math.toRadians(Flight.roll());
    }

    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Options;getCameraType()Lnet/minecraft/client/CameraType;", ordinal = 0))
    private void truePerspective$direction(float partialTick, CallbackInfo info) {
        if (OwnCamera.active()) {
            var player = Minecraft.getInstance().player;
            setRotation(OwnCamera.yaw(player), OwnCamera.pitch(player));
        }
    }

    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0))
    private void truePerspective$position(Camera camera, float forward, float up, float right, Operation<Void> original,
                                          @Local(argsOnly = true) float partialTick) {
        if (OwnCamera.active()) {
            setPosition(OwnCamera.place(Minecraft.getInstance().player, position(), partialTick));
        } else {
            original.call(camera, forward, up, right);
        }
    }
}
