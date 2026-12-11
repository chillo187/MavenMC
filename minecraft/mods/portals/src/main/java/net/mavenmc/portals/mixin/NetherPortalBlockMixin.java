package net.mavenmc.portals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.PortalRouter;
import net.mavenmc.portals.shape.FreeShapes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nether portal hooks. Fabric API has no event for either point, so a mixin is needed.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
    /**
     * Smart Return and fixed links: vanilla picks the closest portal near the scaled position; we swap in the portal
     * the player came from or the linked portal (hook point as in NetherPortalFix's 26.3 version). Everything after the
     * choice (exit rectangle, rotation, portal creation if nothing is found) stays vanilla.
     */
    @ModifyExpressionValue(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;findClosestPortalPosition(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/level/border/WorldBorder;)Ljava/util/Optional;"))
    private Optional<BlockPos> truePortals$chooseExit(Optional<BlockPos> vanillaChoice, ServerLevel target, Entity entity) {
        return PortalRouter.chooseExit(target, entity, vanillaChoice);
    }

    /**
     * Piglin switch: in vanilla the nether portal's random tick does nothing but spawn zombified piglins, so skipping it
     * switches exactly that off (as No More Piglin Portal Spawning does, but as a setting that defaults to vanilla).
     */
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void truePortals$piglinSpawning(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!TruePortals.config().piglinSpawning()) {
            ci.cancel();
        }
    }

    /**
     * Free shapes: vanilla closes a portal after a neighbour change unless it finds a full obsidian rectangle. A portal
     * of any form (or with other frame blocks from the settings) stays open while its frame is still closed (as in
     * Custom Nether Portals, but checked with the real shape instead of "neighbour is obsidian").
     */
    @Inject(method = "updateShape", at = @At("RETURN"), cancellable = true)
    private void truePortals$keepFreeShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                           BlockPos neighborPos, BlockState neighborState, RandomSource random,
                                           CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue().isAir() && FreeShapes.stillClosed(level, pos, state)) {
            cir.setReturnValue(state);
        }
    }
}
