package net.mavenmc.combat.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.mavenmc.combat.client.CombatModeClient;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Travel mode: a sheathed weapon is not drawn in the hand (SheathLayer draws it on the body). Mixin justification:
 * Fabric API can add render layers but not hide what the vanilla held-item layer draws.
 */
@Mixin(ItemInHandLayer.class)
abstract class ItemInHandLayerMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void trueCombat$sheathed(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm,
                                    PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo info) {
        if (state instanceof AvatarRenderState avatar && CombatModeClient.sheathed(avatar.id) && CombatModeClient.isWeapon(stack)) {
            info.cancel();
        }
    }
}
