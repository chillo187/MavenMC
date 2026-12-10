package net.mavenmc.hud.mixin;

import net.mavenmc.hud.server.PickupServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Partial pick-ups for the Pick-up Notifier (package I3c, like Pick Up Notifier's server part): when only part
 * of a stack fits into the inventory, the game moves those items but sends no pick-up packet. We compare the
 * stack size before and after and tell the picking player the amount. Read-only, the pick-up is unchanged.
 * Why a mixin: Fabric API has no pick-up event.
 */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Unique
    private int trueHud$countBefore;

    @Shadow
    public abstract net.minecraft.world.item.ItemStack getItem();

    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void trueHud$beforeTouch(Player player, CallbackInfo ci) {
        trueHud$countBefore = getItem().getCount();
    }

    @Inject(method = "playerTouch", at = @At("RETURN"))
    private void trueHud$afterTouch(Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer serverPlayer) {
            ItemEntity self = (ItemEntity) (Object) this;
            // Fully picked up: the entity is gone and the game sent its packet. Partial: it stays, smaller, no packet.
            if (!self.isRemoved()) {
                int after = getItem().getCount();
                if (after > 0 && after < trueHud$countBefore) {
                    PickupServer.sendExactAmount(serverPlayer, self.getId(), trueHud$countBefore - after);
                }
            }
        }
    }
}
