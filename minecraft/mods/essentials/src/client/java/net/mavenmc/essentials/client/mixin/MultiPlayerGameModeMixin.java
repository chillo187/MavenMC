package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.refill.AutoRefill;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: Fabric has no event for dropping an item with the drop key. Dropping has its own setting in auto
 * refill (package E3), so it must be told apart from using up an item.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "dropItem", at = @At("HEAD"))
    private void trueEssentials$itemDropped(LocalPlayer player, boolean wholeStack, CallbackInfo ci) {
        AutoRefill.itemDropped();
    }
}
