package net.mavenmc.accessories.mixin;

import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification (Kitty Slippers): a creeper hit by a wearer does not turn on it. Revenge targeting is decided
 * only in this goal; no event exists. Port of Artifacts' Fabric {@code HurtByTargetGoalMixin} (MIT).
 */
@Mixin(HurtByTargetGoal.class)
public abstract class HurtByTargetGoalMixin extends TargetGoal {
    private HurtByTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$kittySlippers(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity attacker = mob.getLastHurtByMob();
        if (mob instanceof Creeper && attacker != null && AccessoryAbilities.has(attacker, Ability.CREEPER_REPELLENT)) {
            cir.setReturnValue(false);
        }
    }
}
