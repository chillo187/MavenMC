package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.refill.AutoRefill;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the server tells the client with an entity event that the item in a hand broke. Fabric has no
 * event for it, and the empty slot alone does not show why the tool is gone (auto refill, package E3).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /** Vanilla ids from {@code LivingEntity.handleEntityEvent}: item in the main hand or off-hand broke. */
    @Unique
    private static final byte TRUE_ESSENTIALS$MAIN_HAND_BROKE = 47;
    @Unique
    private static final byte TRUE_ESSENTIALS$OFF_HAND_BROKE = 48;

    @Inject(method = "handleEntityEvent", at = @At("HEAD"))
    private void trueEssentials$itemBroke(byte event, CallbackInfo ci) {
        if (event == TRUE_ESSENTIALS$MAIN_HAND_BROKE) {
            AutoRefill.itemBroke(InteractionHand.MAIN_HAND);
        } else if (event == TRUE_ESSENTIALS$OFF_HAND_BROKE) {
            AutoRefill.itemBroke(InteractionHand.OFF_HAND);
        }
    }
}
