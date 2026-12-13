package net.mavenmc.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.BigDripleafBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Silk Step (spec 3.5 #16): standing on a big dripleaf with Silk Step boots does not tilt it. Why a mixin: the
 * tilt check is private block code; Fabric API has no hook there.
 */
@Mixin(BigDripleafBlock.class)
abstract class BigDripleafBlockMixin {
    @WrapOperation(method = "entityInside", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BigDripleafBlock;canEntityTilt(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean trueEnchanting$silkStep(BlockPos pos, Entity entity, Operation<Boolean> original) {
        if (entity instanceof LivingEntity walker
                && TrueEnchantments.level(walker.getItemBySlot(EquipmentSlot.FEET), TrueEnchantments.SILK_STEP) > 0) {
            return false;
        }
        return original.call(pos, entity);
    }
}
