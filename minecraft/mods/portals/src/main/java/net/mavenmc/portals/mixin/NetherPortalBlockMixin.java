package net.mavenmc.portals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.SmartReturn;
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

/**
 * Nether portal hooks. Fabric API has no event for either point, so a mixin is needed.
 */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalBlockMixin {
    /**
     * Smart Return: vanilla picks the closest portal near the scaled position; we swap in the portal the player came
     * from when he walks back through his arrival portal (hook point as in NetherPortalFix's 26.3 version). Everything
     * after the choice (exit rectangle, rotation, portal creation if nothing is found) stays vanilla.
     */
    @ModifyExpressionValue(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;findClosestPortalPosition(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/level/border/WorldBorder;)Ljava/util/Optional;"))
    private Optional<BlockPos> truePortals$smartReturn(Optional<BlockPos> vanillaChoice, ServerLevel target, Entity entity) {
        return SmartReturn.chooseExit(target, entity, vanillaChoice);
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
}
