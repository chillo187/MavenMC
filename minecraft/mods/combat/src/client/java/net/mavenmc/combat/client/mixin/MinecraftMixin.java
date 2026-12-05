package net.mavenmc.combat.client.mixin;

import net.mavenmc.combat.client.AttackClient;
import net.mavenmc.combat.client.GuardClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the vanilla attack click with a True Combat combo attack while a weapon is held (combat system plan 3.3).
 *
 * <p>Mixin justification: Fabric API has no client event for the attack key before vanilla attacks; its
 * {@code AttackEntityCallback} fires only when an entity is targeted and cannot start an attack into the air.
 * {@code Minecraft.startAttack} is the single entry point of the attack click; looking at a block keeps vanilla
 * mining, and the injection does nothing when the server does not run the attack engine. Blocks without collision
 * (grass, flowers, …) are swung through with a weapon (Epic Fight), so holding the button must not mine them either:
 * {@code continueAttack} is the only place of held-down mining.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void trueCombat$comboAttack(CallbackInfoReturnable<Boolean> info) {
        if (AttackClient.onAttackPressed((Minecraft) (Object) this)) {
            info.setReturnValue(false);
        }
    }

    /**
     * The use key raises the guard with a weapon that can guard (Epic Fight), instead of vanilla's use. Mixin
     * justification: Fabric API's {@code UseItemCallback} runs on both sides only after the client already decided
     * to use the item (and swung the arm); the guard must replace the use on the client.
     */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void trueCombat$guard(CallbackInfo info) {
        if (GuardClient.handlesUse((Minecraft) (Object) this)) {
            info.cancel();
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void trueCombat$swingThroughGrass(boolean down, CallbackInfo info) {
        if (down && AttackClient.blocksMining((Minecraft) (Object) this)) {
            info.cancel();
        }
    }
}
