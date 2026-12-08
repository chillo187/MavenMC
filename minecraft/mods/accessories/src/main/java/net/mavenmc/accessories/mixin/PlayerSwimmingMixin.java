package net.mavenmc.accessories.mixin;

import net.mavenmc.accessories.Ability;
import net.mavenmc.accessories.AccessoryAbilities;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification (Charm of Sinking, owner decision 2026-12-08): the wearer moves freely in water instead of
 * swimming – it never enters the swimming pose. Artifacts does this on Fabric through the Expandability library
 * (PlayerSwimCallback), which we do not use; vanilla decides swimming only in {@code updateSwimming}. Runs on client
 * and server.
 */
@Mixin(Player.class)
public abstract class PlayerSwimmingMixin {
    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
    private void trueAccessories$noSwimming(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.isInWater() && AccessoryAbilities.has(self, Ability.SINKING)) {
            self.setSwimming(false);
            ci.cancel();
        }
    }
}
