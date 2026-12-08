package net.mavenmc.combat.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.mavenmc.combat.client.RangedAnimations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Grip of the trident: it is held 0.37 blocks further along the shaft than other items
 * (its Tool joint correction is translate(0, 0, -0.5) instead of the general translate(0, 0, -0.13)), so the hands
 * grip the shaft and the trident does not lie through the body. Only while a PAL animation drives the pose.
 *
 * <p>Bows and crossbows are held in the left hand, as in the reference (its ranged renderer always draws them at the left
 * tool joint, with the right hand's item display): while a ranged animation drives the pose, the two hands' items swap.
 * While a bow is drawn and that hand is free, the right hand holds the arrow on the string.
 *
 * <p>Mixin justification: Fabric API has no hook between the held-item pose and the item submit; the shift must come
 * after PAL's item-bone rotation (same injection point as PAL, lower priority = applied after it).
 */
@Mixin(value = ItemInHandLayer.class, priority = 1100)
public class ItemInHandLayerMixin {
    /** the trident grip minus its general grip, in the held item's frame (blocks). */
    private static final float TRIDENT_SHIFT = 0.37F;

    @Unique
    private static boolean trueCombat$swapping;
    /** While the arrow on the string is drawn in the right hand. */
    @Unique
    private static boolean trueCombat$arrow;

    @Shadow
    protected void submitArmWithItem(ArmedEntityRenderState renderState, ItemStackRenderState itemStackRenderState, ItemStack itemStack,
                                     HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int light) {
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void trueCombat$rangedInLeftHand(ArmedEntityRenderState renderState, ItemStackRenderState itemStackRenderState, ItemStack itemStack,
                                            HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (trueCombat$swapping || !RangedAnimations.rangedInRightHand(renderState.rightHandItemStack)
                || !(renderState instanceof IAvatarAnimationState state) || state.playerAnimLib$getAnimManager() == null
                || !state.playerAnimLib$getAnimManager().isActive() || !RangedAnimations.leftHanded()) {
            return;
        }
        // The right arm's call draws both items swapped (the left arm's call may not come when that hand is empty).
        if (arm == HumanoidArm.RIGHT) {
            trueCombat$swapping = true;
            try {
                submitArmWithItem(renderState, renderState.rightHandItemState, renderState.rightHandItemStack, HumanoidArm.LEFT, poseStack, collector, light);
                if ((renderState.leftHandItemStack.isEmpty() || RangedAnimations.isArrow(renderState.leftHandItemStack))
                        && RangedAnimations.drawsBow(renderState)) {
                    ItemStack arrow = RangedAnimations.arrowInHand(renderState);
                    trueCombat$arrow = true;
                    submitArmWithItem(renderState, RangedAnimations.arrowState(renderState, arrow), arrow, HumanoidArm.RIGHT, poseStack, collector, light);
                } else {
                    submitArmWithItem(renderState, renderState.leftHandItemState, renderState.leftHandItemStack, HumanoidArm.RIGHT, poseStack, collector, light);
                }
            } finally {
                trueCombat$swapping = false;
                trueCombat$arrow = false;
            }
        }
        ci.cancel();
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void trueCombat$tridentGrip(ArmedEntityRenderState renderState, ItemStackRenderState itemStackRenderState, ItemStack itemStack,
                                        HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (itemStack.is(Items.TRIDENT) && renderState instanceof IAvatarAnimationState state
                && state.playerAnimLib$getAnimManager() != null && state.playerAnimLib$getAnimManager().isActive()) {
            poseStack.translate(0.0F, TRIDENT_SHIFT, 0.0F);
        }
        if (trueCombat$arrow && arm == HumanoidArm.RIGHT) {
            RangedAnimations.arrowGrip(poseStack);
        }
        if (trueCombat$swapping && arm == HumanoidArm.LEFT) {
            // The reference's left tool joint corrections for its ranged weapons, relative to the general one
            // (translate(0, 0, -0.13) rotX(-90)): crossbow none at all, bow translate(0.07, 0, -0.15) rotY(-8) rotX(-90).
            if (itemStack.getItem() instanceof net.minecraft.world.item.CrossbowItem) {
                poseStack.translate(0.0F, -0.13F, 0.0F);
                poseStack.rotateDegrees(com.mojang.math.Axis.XP, 90.0F);
            } else {
                poseStack.translate(0.07F, 0.02F, 0.0F);
                poseStack.rotateDegrees(com.mojang.math.Axis.ZP, -8.0F);
            }
        }
    }
}
