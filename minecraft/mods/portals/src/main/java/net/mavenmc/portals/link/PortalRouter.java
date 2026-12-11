package net.mavenmc.portals.link;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.config.PortalsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Picks the exit portal when something travels through a nether portal: Smart Return (players) first, then a fixed
 * link, otherwise vanilla's choice. Afterwards it records the trip for both features. Does nothing when both are off.
 */
public final class PortalRouter {
    /** Departures older than this are dropped (the trip was cancelled, e.g. by another mod). */
    private static final long DEPARTURE_TTL_TICKS = 600;
    private static final int PRUNE_ABOVE = 256;

    /** Something is leaving through a portal: where from, and into which dimension. */
    private record Departure(ResourceKey<Level> from, BlockPos entry, ResourceKey<Level> to, long gameTime) {
    }

    /** Filled when the exit portal is chosen, read right after the dimension change. Server thread only. */
    private static final Map<UUID, Departure> DEPARTURES = new HashMap<>();

    private PortalRouter() {
    }

    public static void register() {
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(PortalRouter::arrived);
        ServerEntityLevelChangeEvents.AFTER_ENTITY_CHANGE_LEVEL.register((original, arrived, origin, destination) ->
                arrived(arrived, origin, destination));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> DEPARTURES.remove(handler.getPlayer().getUUID()));
    }

    /** Called by the nether portal with vanilla's choice of the exit portal in {@code target}. */
    public static Optional<BlockPos> chooseExit(ServerLevel target, Entity entity, Optional<BlockPos> vanillaChoice) {
        PortalsConfig config = TruePortals.config();
        if (!config.smartReturn() && !config.fixedLinks()) {
            return vanillaChoice;
        }
        ResourceKey<Level> from = entity.level().dimension();
        BlockPos entry = entryPosition(entity);
        rememberDeparture(entity, new Departure(from, entry, target.dimension(), entity.level().getGameTime()));
        if (config.smartReturn() && entity instanceof ServerPlayer player) {
            Optional<BlockPos> origin = SmartReturn.findOrigin(player, from, entry, target).filter(pos -> sameColor(target, pos));
            if (origin.isPresent()) {
                return origin;
            }
        }
        if (config.fixedLinks()) {
            Optional<BlockPos> linked = FixedPortalLinks.target(target.getServer(), from, entry, target).filter(pos -> sameColor(target, pos));
            if (linked.isPresent()) {
                return linked;
            }
        }
        return vanillaChoice;
    }

    /** Portal colours (owner rule 2026-12-12): a portal only leads to a portal of its own colour. */
    private static boolean sameColor(ServerLevel level, BlockPos pos) {
        return PortalColors.colorOf(level.getBlockState(pos)) == PortalColors.travelling();
    }

    private static void arrived(Entity entity, ServerLevel origin, ServerLevel destination) {
        Departure departure = DEPARTURES.remove(entity.getUUID());
        if (departure == null || departure.from() != origin.dimension() || departure.to() != destination.dimension()) {
            return;
        }
        BlockPos feet = entity.blockPosition();
        BlockPos arrival = destination.getBlockState(feet).is(Blocks.NETHER_PORTAL) ? feet : feet.above();
        if (!destination.getBlockState(arrival).is(Blocks.NETHER_PORTAL)) {
            return;
        }
        PortalsConfig config = TruePortals.config();
        if (config.smartReturn() && entity instanceof ServerPlayer player) {
            SmartReturn.remember(player, destination, arrival, origin.dimension(), departure.entry());
        }
        if (config.fixedLinks()) {
            FixedPortalLinks.linkIfFree(origin, departure.entry(), destination, arrival);
        }
    }

    private static void rememberDeparture(Entity entity, Departure departure) {
        if (DEPARTURES.size() > PRUNE_ABOVE) {
            DEPARTURES.values().removeIf(d -> departure.gameTime() - d.gameTime() > DEPARTURE_TTL_TICKS);
        }
        DEPARTURES.put(entity.getUUID(), departure);
    }

    /** The portal block the entity stepped into (falls back to its feet). */
    private static BlockPos entryPosition(Entity entity) {
        if (entity.portalProcess != null && entity.portalProcess.getEntryPosition() != null) {
            return entity.portalProcess.getEntryPosition().immutable();
        }
        return entity.blockPosition();
    }
}
