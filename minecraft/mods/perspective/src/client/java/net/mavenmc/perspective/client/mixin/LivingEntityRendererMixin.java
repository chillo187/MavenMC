package net.mavenmc.perspective.client.mixin;

import net.mavenmc.perspective.client.fade.CharacterFade;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import com.llamalad7.mixinextras.sugar.Local;

/**
 * Draws the own character semi-transparent when the camera is near. Mixin justification: Fabric API can add layers but
 * not change the existing ones. The model and all layers (armor, held items, parts of other mods) go through the one
 * collector that is replaced here.
 */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @ModifyVariable(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), argsOnly = true)
    private SubmitNodeCollector truePerspective$fade(SubmitNodeCollector collector, @Local(argsOnly = true) LivingEntityRenderState state) {
        return CharacterFade.wrap(collector, state);
    }
}
