package net.mavenmc.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.mavenmc.enchanting.TrueEnchanting;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Enchanter Fix (spec 3.4): a block between the table and a bookshelf that is not a full block (carpet, torch,
 * lantern, fence, sign, furniture of other mods …) no longer blocks the bookshelf; full blocks still do, as in
 * vanilla. A rule instead of the reference data pack's list of 1,176 blocks, so new and modded blocks work.
 * Why a mixin: vanilla only lets blocks of one tag through, and a tag cannot express "not a full block".
 * Runs on both sides (offers on the server, the floating letters on the client).
 */
@Mixin(EnchantingTableBlock.class)
abstract class EnchantingTableBlockMixin {
    @WrapOperation(method = "isValidBookShelf", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean trueEnchanting$decorationsTransmit(BlockState state, TagKey<Block> tag, Operation<Boolean> original,
                                                             @Local(argsOnly = true) Level level,
                                                             @Local(argsOnly = true, ordinal = 0) BlockPos table,
                                                             @Local(argsOnly = true, ordinal = 1) BlockPos offset) {
        if (original.call(state, tag)) {
            return true;
        }
        if (tag != BlockTags.ENCHANTMENT_POWER_TRANSMITTER || !TrueEnchanting.config().enchanterFix()) {
            return false;
        }
        BlockPos between = table.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2);
        return !state.isCollisionShapeFullBlock(level, between);
    }
}
