package net.mavenmc.combat.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Access to the attack cooldown. Mixin justification: True Combat attacks have no vanilla attack cooldown (the attack
 * speed sets the animation speed), so every hit of a combo is dealt at full strength; vanilla offers no setter and
 * Fabric API no event for the attack strength.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("attackStrengthTicker")
    void trueCombat$setAttackStrengthTicker(int ticks);
}
