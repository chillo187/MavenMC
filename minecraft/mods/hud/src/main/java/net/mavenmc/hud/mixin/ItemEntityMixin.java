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
 * Exact amount for partial pick-ups (Pick-up Notifier, package I3c, like Pick Up Notifier's server part): when
 * the inventory is nearly full the game still reports the whole stack as picked up. We compare the stack size
 * before and after and send the real amount to the picking player. Read-only, the pick-up itself is unchanged.
 * Why a mixin: Fabric API has no pick-up event with the amount.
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
            // Fully picked up: the entity is gone and the game's amount is right. Partial: it stays, smaller.
            if (!self.isRemoved()) {
                int after = getItem().getCount();
                if (after > 0 && after < trueHud$countBefore) {
                    PickupServer.sendExactAmount(serverPlayer, self.getId(), trueHud$countBefore - after);
                }
            }
        }
    }
}
