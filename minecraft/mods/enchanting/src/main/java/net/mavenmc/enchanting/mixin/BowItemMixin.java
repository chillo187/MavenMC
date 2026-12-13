package net.mavenmc.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.mavenmc.enchanting.effect.Quickdraw;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quickdraw (spec 3.5 #7): the arrow's power is computed from the drawing ticks counted faster. Why a mixin:
 * 26.3 has no enchantment effect component for bow drawing (only for crossbow charging) and no Fabric hook.
 */
@Mixin(BowItem.class)
abstract class BowItemMixin {
    @WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BowItem;getPowerForTime(I)F"))
    private float trueEnchanting$quickdraw(int ticks, Operation<Float> original,
                                           @Local(argsOnly = true) ItemStack bow, @Local(argsOnly = true) LivingEntity user) {
        return original.call(Quickdraw.ticks(user, bow, ticks));
    }
}
