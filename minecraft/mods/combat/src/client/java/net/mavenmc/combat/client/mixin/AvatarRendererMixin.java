package net.mavenmc.combat.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.combat.client.DodgeAnimations;
import net.mavenmc.combat.dodge.DodgeMath;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns the whole player body once around its middle during a dodge roll (spec D12).
 *
 * <p>Mixin justification: Fabric API has no hook to change an entity's model transform. {@code setupRotations} is
 * where vanilla turns the body (sleeping, swimming, elytra); the injection only adds a rotation while a roll is
 * playing and changes nothing otherwise. At its start the pose stack still has world orientation, so the roll
 * axis can be given in world space.
 */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Unique
    private static final Quaternionf TRUE_COMBAT$ROTATION = new Quaternionf();

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"))
    private void trueCombat$rollBody(AvatarRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo info) {
        float progress = DodgeAnimations.progress(state.id, state.ageInTicks);
        if (progress < 0) {
            return;
        }
        float x = DodgeAnimations.directionX(state.id);
        float z = DodgeAnimations.directionZ(state.id);
        // Axis = up × direction, so the head moves towards the roll direction first (forward somersault).
        float length = (float) Math.sqrt(x * x + z * z);
        if (length < 1.0E-4F) {
            return;
        }
        float angle = (float) Math.toRadians(DodgeMath.rollAngle(progress));
        TRUE_COMBAT$ROTATION.rotationAxis(angle, z / length, 0.0F, -x / length);
        poseStack.rotateAround(TRUE_COMBAT$ROTATION, 0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
        DodgeAnimations.countFrame();
    }
}
