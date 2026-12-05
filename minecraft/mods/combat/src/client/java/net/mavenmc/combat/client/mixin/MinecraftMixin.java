package net.mavenmc.combat.client.mixin;

import net.mavenmc.combat.client.AttackClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the vanilla attack click with a True Combat combo attack while a weapon is held (combat system plan 3.3).
 *
 * <p>Mixin justification: Fabric API has no client event for the attack key before vanilla attacks; its
 * {@code AttackEntityCallback} fires only when an entity is targeted and cannot start an attack into the air.
 * {@code Minecraft.startAttack} is the single entry point of the attack click; looking at a block keeps vanilla
 * mining, and the injection does nothing when the server does not run the attack engine.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void trueCombat$comboAttack(CallbackInfoReturnable<Boolean> info) {
        if (AttackClient.onAttackPressed((Minecraft) (Object) this)) {
            info.setReturnValue(false);
        }
    }
}
