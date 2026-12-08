package net.mavenmc.accessories.mixin;

import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin justification (Kitty Slippers, owner decision 2026-12-08): creepers do not choose a wearer as target. The
 * target filter is built in this goal's constructor; no event exists. Port of Artifacts' Fabric
 * {@code NearestAttackableTargetGoalMixin} (MIT).
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin<T extends LivingEntity> extends TargetGoal {
    @Shadow
    @Final
    protected Class<T> targetType;

    private NearestAttackableTargetGoalMixin(Mob mob, boolean mustSee) {
        super(mob, mustSee);
    }

    @ModifyArg(method = "<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;IZZLnet/minecraft/world/entity/ai/targeting/TargetingConditions$Selector;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;selector(Lnet/minecraft/world/entity/ai/targeting/TargetingConditions$Selector;)Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;"))
    private TargetingConditions.@Nullable Selector trueAccessories$kittySlippers(TargetingConditions.@Nullable Selector selector) {
        if (!(mob instanceof Creeper) || targetType != Player.class) {
            return selector;
        }
        TargetingConditions.Selector noSlippers = (entity, level) -> !AccessoryAbilities.has(entity, Ability.CREEPER_REPELLENT);
        return selector == null ? noSlippers : (entity, level) -> selector.test(entity, level) && noSlippers.test(entity, level);
    }
}
