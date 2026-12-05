package net.mavenmc.timber.mixin;

import net.mavenmc.timber.fell.ChopSpeed;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bigger trees take longer to chop (owner request, see {@link ChopSpeed}).
 *
 * <p>Mixin justification: Fabric API has no break-speed event. {@code getDestroyProgress} is the single value
 * both the client (break animation) and the server (break validation) use, so dividing it here keeps both
 * sides in agreement. Only the return value of logs is changed.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateBaseMixin {
    @Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
    private void trueTimber$slowBigTrees(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> result) {
        int divisor = ChopSpeed.divisor((BlockState) (Object) this, player, level, pos);
        if (divisor > 1) {
            result.setReturnValue(result.getReturnValueF() / divisor);
        }
    }
}
