package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin justification (S2 abilities, owner decision 2026-12-08; ported from Artifacts, MIT). Vanilla and Fabric API
 * have no hooks for these three values:
 * <ul>
 *   <li>Strider shoes: stand on lava while sneaking – vanilla's own {@code canStandOnFluid} (used by striders);</li>
 *   <li>drinking hats: use duration of food and drinks (eating speed 1.5, drinking speed 2.5);</li>
 *   <li>golden hook: +50 % experience from creatures killed by the wearer.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    public abstract ItemStack getItemInHand(InteractionHand hand);

    @Shadow
    public abstract Player getLastHurtByPlayer();

    @ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
    private boolean trueAccessories$striderShoes(boolean original, FluidState fluid) {
        LivingEntity self = (LivingEntity) (Object) this;
        return original || fluid.is(FluidTags.LAVA) && self.isShiftKeyDown()
                && AccessoryAbilities.has(self, Ability.LAVA_WALKING);
    }

    @ModifyExpressionValue(method = "startUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getUseDuration(Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int trueAccessories$drinkingHat(int duration, InteractionHand hand) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (duration <= 0) {
            return duration;
        }
        ItemUseAnimation animation = getItemInHand(hand).getUseAnimation();
        if (animation == ItemUseAnimation.EAT && AccessoryAbilities.has(self, Ability.EATING_SPEED)) {
            return Math.max(1, Math.round(duration / 1.5F));
        }
        if (animation == ItemUseAnimation.DRINK && AccessoryAbilities.has(self, Ability.DRINKING_SPEED)) {
            return Math.max(1, Math.round(duration / 2.5F));
        }
        return duration;
    }

    @ModifyArg(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"),
            index = 2)
    private int trueAccessories$goldenHook(int experience) {
        Player killer = getLastHurtByPlayer();
        if (experience <= 0 || (Object) this instanceof Player || killer == null
                || !AccessoryAbilities.has(killer, Ability.EXPERIENCE)) {
            return experience;
        }
        return (int) Math.round(experience * 1.5);
    }
}
