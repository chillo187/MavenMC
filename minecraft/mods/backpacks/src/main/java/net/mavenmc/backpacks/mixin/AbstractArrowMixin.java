package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.Quiver;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shot arrows picked up from the ground go into the quiver if it already holds that type (owner 2026-12-11).
 * Justification: Fabric API has no pickup event for arrow entities; vanilla puts them straight into the inventory in
 * {@code tryPickup}. Returning true lets vanilla finish the pickup (animation, removal) as usual.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    @Shadow
    public AbstractArrow.Pickup pickup;

    @Shadow
    protected abstract ItemStack getPickupItem();

    @Inject(method = "tryPickup", at = @At("HEAD"), cancellable = true)
    private void trueBackpacks$pickUpIntoQuiver(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (pickup == AbstractArrow.Pickup.ALLOWED && player instanceof ServerPlayer
                && Quiver.pickUpWhole(player, getPickupItem())) {
            cir.setReturnValue(true);
        }
    }
}
