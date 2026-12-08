package net.mavenmc.healthbar.client.mixin;

import net.mavenmc.healthbar.client.ServerHits;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reads the real damage of a hit on the integrated server (singleplayer; this client-only mod is never loaded on a
 * dedicated server). {@code getDamageAfterMagicAbsorb} is the last step of the damage calculation before absorption
 * and the health clamp at 0, so its result is the damage that really happened (owner request 2026-12-08). Fabric
 * API has no damage event with the final amount. Nothing is changed – the value is only copied.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
    private void trueHealthbar$realDamage(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (!ServerHits.listening()) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) {
            return;
        }
        Entity attacker = source.getEntity();
        ServerHits.add(self.getId(), cir.getReturnValueF(), attacker == null ? -1 : attacker.getId());
    }
}
