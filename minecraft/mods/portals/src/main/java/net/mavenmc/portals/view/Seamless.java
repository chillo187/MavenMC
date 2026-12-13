package net.mavenmc.portals.view;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.ExitTurn;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seamless passage through portals that show the other end (owner 2026-12-13: walking in must feel like walking on in
 * the other place – no break, no flash of what lies behind the portal). The client moves its own player the moment the
 * eye reaches the portal (it has to: any answer from the server comes pictures too late) and tells the server; the
 * server checks the request and moves its player the same way, without sending the position back. For players who see
 * through portals the normal portal travel (waiting time, warp, teleport on touch) is switched off at these portals.
 * Upright portals in the same dimension only.
 */
public final class Seamless {
    /** How far from the portal the server's own idea of the player may be when the request arrives. */
    private static final double REACH = 4.0;
    /** Players who see through portals → the render distance their game reported. */
    private static final Map<UUID, Integer> PLAYERS = new ConcurrentHashMap<>();
    /** Client side: whether the local player passes the portal at a position seamlessly (set by the client). */
    private static volatile BiPredicate<Entity, BlockPos> clientCheck = (entity, pos) -> false;

    private Seamless() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SeamlessStatePayload.TYPE, SeamlessStatePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SeamlessTravelPayload.TYPE, SeamlessTravelPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SeamlessStatePayload.TYPE, (payload, context) -> {
            if (payload.on()) {
                PLAYERS.put(context.player().getUUID(), Math.clamp(payload.renderDistance(), 2, 64));
            } else {
                PLAYERS.remove(context.player().getUUID());
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(SeamlessTravelPayload.TYPE,
                (payload, context) -> travel(context.player(), payload.cell(), payload.positiveSide()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PLAYERS.remove(handler.getPlayer().getUUID()));
    }

    public static void clientCheck(BiPredicate<Entity, BlockPos> check) {
        clientCheck = check;
    }

    /**
     * Whether the normal portal handling (waiting time, warp, teleport) is skipped for this entity in the portal block
     * at {@code pos}, because it passes that portal seamlessly.
     */
    public static boolean suppresses(Level level, Entity entity, BlockPos pos) {
        if (level.isClientSide()) {
            return clientCheck.test(entity, pos);
        }
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel) || player.isPassenger()) {
            return false;
        }
        Integer renderDistance = PLAYERS.get(player.getUUID());
        if (renderDistance == null) {
            return false;
        }
        ViewLinksPayload.Link link = ViewLinks.find(serverLevel, pos);
        if (link == null || !uprightPair(serverLevel, link)) {
            return false;
        }
        // One chunk less than the client allows itself: at the edge of its range the normal travel must stay possible.
        Vec3 other = ViewPortals.aabb(link.to()).getCenter();
        return ViewRange.reachable(player.getX(), player.getZ(), other.x, other.z, renderDistance - 1);
    }

    public static boolean uprightPair(Level level, ViewLinksPayload.Link link) {
        return ViewPortals.upright(ViewPortals.state(level, link.from())) && ViewPortals.upright(ViewPortals.state(level, link.to()));
    }

    /** The server's part of a passage the client has already made. */
    static void travel(ServerPlayer player, BlockPos cell, boolean positiveSide) {
        if (!(player.level() instanceof ServerLevel level) || !PLAYERS.containsKey(player.getUUID()) || !player.isAlive()
                || player.isPassenger() || player.isSpectator()) {
            return;
        }
        ViewLinksPayload.Link link = ViewLinks.find(level, cell);
        if (link == null) {
            return;
        }
        AABB from = ViewPortals.aabb(link.from());
        if (!from.inflate(REACH).contains(player.getEyePosition())) {
            TruePortals.LOGGER.debug("[{}] Seamless passage of {} refused: too far from the portal.", TruePortals.MOD_ID,
                    player.getScoreboardName());
            return;
        }
        BlockState fromState = ViewPortals.state(level, link.from());
        BlockState toState = ViewPortals.state(level, link.to());
        if (!ViewPortals.upright(fromState) || !ViewPortals.upright(toState)) {
            return;
        }
        Vec3 fromCenter = from.getCenter();
        Vec3 toCenter = ViewPortals.aabb(link.to()).getCenter();
        boolean turned = ExitTurn.turns(fromState, toState);
        Vec3 normal = ViewPortals.normal(fromState, link.from());
        // The same step the client made: from the entry surface on its side to the exit surface at the other end.
        Vec3 away = positiveSide ? normal.scale(-1) : normal;
        Vec3 cutNormal = turned ? ExitTurn.quarter(away) : away;
        Vec3 target = ViewPlace.carry(player.position(), fromCenter, ViewPlace.passage(toCenter, cutNormal), turned);
        if (!level.isLoaded(BlockPos.containing(target))) {
            return;
        }
        if (turned) {
            player.setDeltaMovement(ExitTurn.quarter(player.getDeltaMovement()));
        }
        // No position packet back to the client: it is already there, and a correction would jerk it back.
        player.snapTo(target.x, target.y, target.z);
        player.connection.resetPosition();
        player.setPortalCooldown();
    }
}
