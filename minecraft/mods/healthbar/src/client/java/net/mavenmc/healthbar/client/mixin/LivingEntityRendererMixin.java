package net.mavenmc.healthbar.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.healthbar.client.HealthBarRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the health bar with every living entity. Fabric API has no event per rendered entity outside the model
 * (render layers are drawn inside the rotated, scaled model space, where a camera-facing bar above the head cannot be
 * placed reliably), so the bar hooks the end of the vanilla extract and submit steps, like the vanilla name tag.
 * All players are covered too: their renderer does not override these methods.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void trueHealthbar$extract(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        HealthBarRenderer.extract(entity, state, partialTick);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("TAIL"))
    private void trueHealthbar$submit(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                      CameraRenderState camera, CallbackInfo ci) {
        HealthBarRenderer.submit(state, poseStack, collector, camera);
    }
}
