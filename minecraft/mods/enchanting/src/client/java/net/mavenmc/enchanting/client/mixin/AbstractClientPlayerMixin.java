package net.mavenmc.enchanting.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.enchanting.effect.Quickdraw;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quickdraw (spec 3.5 #7): the zoom while drawing a bow follows the faster drawing. Why a mixin: the field of
 * view reads the use time of the bow directly; Fabric API has no hook there.
 */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @WrapOperation(method = "getFieldOfViewModifier", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getTicksUsingItem()I"))
    private int trueEnchanting$quickdraw(AbstractClientPlayer player, Operation<Integer> original) {
        return Quickdraw.ticks(player, player.getUseItem(), original.call(player));
    }
}
