package net.mavenmc.combat.mixin;

import net.mavenmc.combat.attack.AttackServer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No vanilla sweep attack on True Combat hits: the swept hit boxes of the attack decide who is hit (Epic Fight does
 * the same). Mixin justification: the sweep is decided inside {@code Player.attack}, which True Combat calls per
 * target to keep vanilla damage, enchantments and durability; Fabric API has no hook for the sweep.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "isSweepAttack", at = @At("HEAD"), cancellable = true)
    private void trueCombat$noSweepOnComboHits(boolean fullStrength, boolean critical, boolean knockback,
                                              CallbackInfoReturnable<Boolean> info) {
        if (AttackServer.dealingHit()) {
            info.setReturnValue(false);
        }
    }
}
