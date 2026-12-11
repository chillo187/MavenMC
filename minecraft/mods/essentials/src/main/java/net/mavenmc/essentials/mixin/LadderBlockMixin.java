package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.Climbing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: free ladders (package B2) change where a vanilla ladder may stay. Fabric API has no hook for the
 * survival rule of a vanilla block. With the rule switched off (or on servers without the mod) nothing changes.
 */
@Mixin(LadderBlock.class)
public abstract class LadderBlockMixin {
    @Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$freeLadder(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Climbing.freeLadderHolds(state, level, pos)) {
            cir.setReturnValue(true);
        }
    }

    /** Vanilla only checks the wall behind; a free ladder also falls when the block below or the ladder above goes. */
    @Inject(method = "updateShape", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$freeLadderSupport(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                                  Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random,
                                                  CallbackInfoReturnable<BlockState> cir) {
        BlockState result = cir.getReturnValue();
        if (direction.getAxis() == Direction.Axis.Y && result.getBlock() instanceof LadderBlock && !result.canSurvive(level, pos)) {
            cir.setReturnValue(Blocks.AIR.defaultBlockState());
        }
    }
}
