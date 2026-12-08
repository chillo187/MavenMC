package net.mavenmc.combat.mixin;

import net.mavenmc.combat.attack.StunServer;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hit stun: a stunned mob skips its AI step (goals, targeting, navigation, melee and ranged attacks) and stands
 * still; physics (gravity, knockback) still run. Mixin justification: Fabric API has no event to pause a mob's AI,
 * and doing it here covers every mob's attacks at once instead of patching each attack goal.
 */
@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void trueCombat$stunned(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (StunServer.isStunned(self)) {
            self.xxa = 0.0F;
            self.zza = 0.0F;
            self.setJumping(false);
            ci.cancel();
        }
    }
}
