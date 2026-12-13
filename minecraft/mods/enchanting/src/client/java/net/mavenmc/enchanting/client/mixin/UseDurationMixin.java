package net.mavenmc.enchanting.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.enchanting.effect.Quickdraw;
import net.minecraft.client.renderer.item.properties.numeric.UseDuration;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Quickdraw (spec 3.5 #7): the bow's pull animation follows the faster drawing, so it looks fully drawn exactly
 * when the arrow reaches full power. Only items with Quickdraw (bows) change. Why a mixin: the item model
 * property reads the use time directly; Fabric API has no hook there.
 */
@Mixin(UseDuration.class)
abstract class UseDurationMixin {
    @WrapOperation(method = "get", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/properties/numeric/UseDuration;useDuration(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)I"))
    private int trueEnchanting$quickdraw(ItemStack stack, LivingEntity user, Operation<Integer> original) {
        return Quickdraw.ticks(user, stack, original.call(stack, user));
    }
}
