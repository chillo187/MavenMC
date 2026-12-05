package net.mavenmc.combat.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Access to the hurt cooldown of a target. Mixin justification: Epic Fight's attacks give their targets no hurt
 * cooldown (each hit window and every other attacker can hit again); the field is private in 26.3 and Fabric API has
 * no hook for it.
 */
@Mixin(Entity.class)
public interface EntityAccessor {
    @Accessor("invulnerableTime")
    int trueCombat$getInvulnerableTime();

    @Accessor("invulnerableTime")
    void trueCombat$setInvulnerableTime(int ticks);
}
