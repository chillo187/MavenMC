package net.mavenmc.combat.client.mixin;

import net.mavenmc.combat.client.DodgeAnimations;
import net.mavenmc.combat.dodge.DodgeMath;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tucks arms, legs and head in during a dodge roll (spec D12), so the player rolls like a ball.
 *
 * <p>Mixin justification: Fabric API has no hook to pose model parts. The injection runs after vanilla's
 * {@code setupAnim} and only blends the limbs towards the tucked pose while a roll is playing.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Unique
    private static final float TRUE_COMBAT$ARM_TUCK = -1.9F;
    @Unique
    private static final float TRUE_COMBAT$LEG_TUCK = -1.5F;
    @Unique
    private static final float TRUE_COMBAT$HEAD_TUCK = 0.6F;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void trueCombat$tuckLimbs(AvatarRenderState state, CallbackInfo info) {
        float progress = DodgeAnimations.progress(state.id, state.ageInTicks);
        if (progress < 0) {
            return;
        }
        float tuck = DodgeMath.tuck(progress);
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        trueCombat$blend(model.rightArm, TRUE_COMBAT$ARM_TUCK, tuck);
        trueCombat$blend(model.leftArm, TRUE_COMBAT$ARM_TUCK, tuck);
        trueCombat$blend(model.rightLeg, TRUE_COMBAT$LEG_TUCK, tuck);
        trueCombat$blend(model.leftLeg, TRUE_COMBAT$LEG_TUCK, tuck);
        trueCombat$blend(model.head, TRUE_COMBAT$HEAD_TUCK, tuck);
    }

    @Unique
    private static void trueCombat$blend(ModelPart part, float target, float amount) {
        part.xRot = Mth.lerp(amount, part.xRot, target);
        part.yRot = Mth.lerp(amount, part.yRot, 0.0F);
        part.zRot = Mth.lerp(amount, part.zRot, 0.0F);
    }
}
