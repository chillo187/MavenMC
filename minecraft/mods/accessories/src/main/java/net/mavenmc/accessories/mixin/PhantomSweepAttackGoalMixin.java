package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Phantom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Kitty Slippers): an attacking phantom gets hissed at and breaks off its swoop, like vanilla
 * phantoms do near cats. The swoop goal is private to {@code Phantom}; no event exists. Port of Artifacts'
 * {@code PhantomSweepAttackGoalMixin} (MIT).
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomSweepAttackGoal")
public abstract class PhantomSweepAttackGoalMixin {
    @Unique
    private Phantom trueAccessories$phantom;

    @ModifyReceiver(method = "canContinueToUse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/monster/Phantom;getTarget()Lnet/minecraft/world/entity/LivingEntity;"))
    private Phantom trueAccessories$capture(Phantom phantom) {
        trueAccessories$phantom = phantom;
        return phantom;
    }

    @ModifyReturnValue(method = "canContinueToUse", at = @At("RETURN"))
    private boolean trueAccessories$hiss(boolean original) {
        Phantom phantom = trueAccessories$phantom;
        if (!original || phantom == null) {
            return original;
        }
        LivingEntity target = phantom.getTarget();
        if (target != null && phantom.distanceToSqr(target) < 16 * 16
                && AccessoryAbilities.has(target, Ability.PHANTOM_REPELLENT)) {
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.CAT_SOUNDS.get(net.minecraft.world.entity.animal.feline.CatSoundVariants.SoundSet.CLASSIC).adultSounds().hissSound(),
                    target.getSoundSource(), 1F, 1F);
            return false;
        }
        return original;
    }
}
