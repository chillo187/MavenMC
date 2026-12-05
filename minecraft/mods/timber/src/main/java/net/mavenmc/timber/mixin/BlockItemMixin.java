package net.mavenmc.timber.mixin;

import net.mavenmc.timber.tree.LevelTreeView;
import net.mavenmc.timber.tree.PlacedLogs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records logs placed by players, so True Timber never fells buildings (spec T4).
 *
 * <p>Mixin justification: Fabric API has no "block placed by player" event. {@code BlockItem.placeBlock} is
 * the single place where every item-based block placement ends; the injection only reads its result.
 */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @Inject(method = "placeBlock", at = @At("RETURN"))
    private void trueTimber$recordPlacedLog(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()
                && context.getPlayer() != null
                && context.getLevel() instanceof ServerLevel level
                && LevelTreeView.isLog(state)) {
            PlacedLogs.add(level, context.getClickedPos());
        }
    }
}
