package net.mavenmc.combat.client.mixin;

import net.mavenmc.combat.client.DodgeAnimations;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Turns the body into the roll direction during a dodge roll (Epic Fight's dodge turns the model: a sideways roll
 * is a forward roll to the side). The roll itself is Epic Fight's roll animation (Player Animation Library).
 *
 * <p>Mixin justification: Fabric API has no hook to change an entity's model rotation. {@code setupRotations} is
 * where vanilla turns the body by its body yaw; only that value is replaced, and only while a roll is playing.
 */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @ModifyVariable(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float trueCombat$rollBodyYaw(float bodyRot, AvatarRenderState state) {
        float progress = DodgeAnimations.progress(state.id, state.ageInTicks);
        if (progress < 0) {
            return bodyRot;
        }
        DodgeAnimations.countFrame();
        return DodgeAnimations.bodyYaw(state.id);
    }
}
