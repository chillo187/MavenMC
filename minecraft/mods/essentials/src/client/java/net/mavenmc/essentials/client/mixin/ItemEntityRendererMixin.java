package net.mavenmc.essentials.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.essentials.client.gameplay.LootBeamState;
import net.mavenmc.essentials.client.gameplay.LootBeams;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: loot beams (package G3) are drawn with the dropped item; Fabric API has no hook into the
 * rendering of vanilla entities. Without a beam colour nothing more happens.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
            at = @At("TAIL"))
    private void trueEssentials$beamColor(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((LootBeamState) state).trueEssentials$setBeamColor(LootBeams.color(entity));
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"))
    private void trueEssentials$beam(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera,
                                     CallbackInfo ci) {
        int color = ((LootBeamState) state).trueEssentials$beamColor();
        if (color != 0) {
            LootBeams.submit(color, state.ageInTicks, poseStack, collector);
        }
    }
}
