package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackPickup;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: picked-up items should go into the worn backpack first (owner decision 2026-12-05); Fabric API
 * has no event before an item entity is added to the inventory. Whatever the backpack does not take goes on to the
 * vanilla pickup unchanged.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void trueBackpacks$pickUpIntoBackpack(Player player, CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!(player instanceof ServerPlayer) || self.hasPickUpDelay() || self.isRemoved()) {
            return;
        }
        ItemStack stack = self.getItem().copy();
        int before = stack.getCount();
        // Arrows of a type the quiver already holds go into the quiver first, then the rest as usual.
        net.mavenmc.backpacks.Quiver.pickUp(player, stack);
        BackpackPickup.insert(player, stack);
        int taken = before - stack.getCount();
        if (taken <= 0) {
            return;
        }
        player.awardStat(Stats.ITEM_PICKED_UP.get(self.getItem().getItem()), taken);
        if (stack.isEmpty()) {
            player.take(self, taken);
            self.discard();
            ci.cancel();
        } else {
            self.setItem(stack);
        }
    }
}
