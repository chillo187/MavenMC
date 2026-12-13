package net.mavenmc.portals.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.destination.Destinations;
import net.mavenmc.portals.frame.PortalFrames;
import net.mavenmc.portals.link.PortalRouter;
import net.mavenmc.portals.shape.FreeShapes;
import net.mavenmc.portals.style.PortalParticle;
import net.mavenmc.portals.style.PortalStyles;
import net.mavenmc.portals.style.PortalSurface;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BlockUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.portal.TeleportTransition;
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
     * of any form (or with a frame block set in the editor, TP8d) stays open while its frame is still closed (as in
     * Custom Nether Portals, but checked with the real shape instead of "neighbour is obsidian").
     */
    @Inject(method = "updateShape", at = @At("RETURN"), cancellable = true)
    private void truePortals$keepFreeShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                           BlockPos neighborPos, BlockState neighborState, RandomSource random,
                                           CallbackInfoReturnable<BlockState> cir) {
        if (cir.getReturnValue().isAir() && (FreeShapes.stillClosed(level, pos, state) || PortalFrames.keepsOpen(level, pos, state))) {
            cir.setReturnValue(state);
        }
    }

    /**
     * Portal colours (TP4b): the colour is a property of the portal block itself (as in Portals: Relinked). Vanilla
     * offers no way to add a property to an existing block, so this needs a mixin. The first value is the vanilla
     * look, so every existing and newly lit portal stays purple.
     */
    @Inject(method = "createBlockStateDefinition", at = @At("TAIL"))
    private void truePortals$colorProperty(StateDefinition.Builder<Block, BlockState> builder, CallbackInfo ci) {
        builder.add(PortalColors.COLOR, PortalStyles.SURFACE);
    }

    /**
     * Seamless passage: a player who sees through this portal walks through it without a break; the usual handling
     * (waiting time, warp on the client, teleport) is skipped for him here. Both sides, so the client shows no warp.
     */
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void truePortals$seamless(BlockState state, Level level, BlockPos pos, Entity entity,
                                      net.minecraft.world.entity.InsideBlockEffectApplier applier, boolean intersects, CallbackInfo ci) {
        if (net.mavenmc.portals.view.Seamless.suppresses(level, entity, pos)) {
            ci.cancel();
        }
    }

    /**
     * Destinations (TP5a/TP6a) and frequencies (TP8b): a place portal leads to its coordinates, a hub offers its targets,
     * a portal with a code leads to its counterpart in any dimension, or nowhere while the counterpart is missing. Declared before the colour journey so that a cancelled call leaves no journey state behind.
     */
    @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
    private void truePortals$frequency(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<TeleportTransition> cir) {
        Destinations.travel(level, entity, pos).ifPresent(travel -> cir.setReturnValue(travel.transition()));
    }

    /** Remembers the colour of the portal an entity leaves through, so a newly built exit portal gets it too. */
    @Inject(method = "getPortalDestination", at = @At("HEAD"))
    private void truePortals$startJourney(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<TeleportTransition> cir) {
        PortalColors.startJourney(level.getBlockState(pos));
        PortalStyles.startJourney(level, pos);
    }

    @Inject(method = "getPortalDestination", at = @At("RETURN"))
    private void truePortals$endJourney(ServerLevel level, Entity entity, BlockPos pos, CallbackInfoReturnable<TeleportTransition> cir) {
        PortalColors.endJourney();
    }

    /** Vanilla built a new exit portal (no portal near the destination): give it the colour of the entry portal. */
    @ModifyExpressionValue(method = "getExitPortal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalForcer;createPortal(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
    private Optional<BlockUtil.FoundRectangle> truePortals$colorNewPortal(Optional<BlockUtil.FoundRectangle> created, ServerLevel target) {
        PortalColors.colorCreatedPortal(target, created);
        return created;
    }

    /**
     * Coloured particles: the portal's own particles take its colour. Particles are created right inside this method,
     * so the colour is handed over for exactly its duration (client thread only); ender pearls, endermen and ender
     * chests use the same particle type and stay purple.
     */
    @Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
    private void truePortals$particleColorStart(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        PortalStyles.Shown shown = PortalStyles.shown(state, pos);
        PortalColors.particleColor = shown.color();
        // Other particles or another surface (owner request 2026-12-12): the portal shows its own particles instead of
        // vanilla's; the nether surface keeps vanilla's ambient sound.
        PortalParticle particle = shown.particle();
        PortalSurface surface = PortalStyles.surfaceOf(state);
        if (particle == PortalParticle.PORTAL && surface == PortalSurface.NETHER) {
            return;
        }
        ci.cancel();
        try {
            if (surface == PortalSurface.NETHER && random.nextInt(100) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS,
                        0.5F, random.nextFloat() * 0.4F + 0.8F, false);
            }
            for (int i = 0; i < 2; i++) {
                double x = pos.getX() + random.nextDouble();
                double y = pos.getY() + random.nextDouble();
                double z = pos.getZ() + random.nextDouble();
                double speed = particle.drifts() ? 0.02 : 0.0;
                double xd = (random.nextDouble() - 0.5) * speed;
                double yd = (random.nextDouble() - 0.5) * speed;
                double zd = (random.nextDouble() - 0.5) * speed;
                if (particle == PortalParticle.PORTAL || particle == PortalParticle.REVERSE_PORTAL || particle == PortalParticle.ENCHANT) {
                    // These fly towards / away from their start point: give them vanilla's portal spread.
                    xd = (random.nextDouble() - 0.5) * 0.5;
                    yd = (random.nextDouble() - 0.5) * 0.5;
                    zd = (random.nextDouble() - 0.5) * 0.5;
                }
                level.addParticle(particle.type(), x, y, z, xd, yd, zd);
            }
        } finally {
            PortalColors.particleColor = null;
        }
    }

    @Inject(method = "animateTick", at = @At("RETURN"))
    private void truePortals$particleColorEnd(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        PortalColors.particleColor = null;
    }
}
