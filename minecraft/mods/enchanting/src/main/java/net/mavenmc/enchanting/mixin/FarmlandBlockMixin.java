package net.mavenmc.enchanting.mixin;

import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Silk Step (spec 3.5 #16): landing on farmland with Silk Step boots does not trample it; the fall itself
 * works as on any block. Why a mixin: trampling is decided inside the farmland's fall code; Fabric API has no
 * hook there (same place as Enchantments Reforged).
 */
@Mixin(FarmlandBlock.class)
abstract class FarmlandBlockMixin extends Block {
    private FarmlandBlockMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$silkStep(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance, CallbackInfo ci) {
        if (entity instanceof LivingEntity walker
                && TrueEnchantments.level(walker.getItemBySlot(EquipmentSlot.FEET), TrueEnchantments.SILK_STEP) > 0) {
            super.fallOn(level, state, pos, entity, fallDistance);
            ci.cancel();
        }
    }
}
