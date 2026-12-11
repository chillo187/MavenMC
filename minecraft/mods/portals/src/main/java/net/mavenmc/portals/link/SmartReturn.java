package net.mavenmc.portals.link;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Smart Return (TP1): a player who walks back through the nether portal he arrived in comes out at the portal he left
 * from, even if vanilla's search would pick another, closer portal (e.g. one a second player built nearby).
 *
 * <p>Taken from NetherPortalFix and improved:
 * <ul>
 *   <li>works for every dimension pair a nether portal connects, not only overworld and nether;</li>
 *   <li>the arrival portal is remembered as the box of all its blocks, so it matches wherever the player steps in;</li>
 *   <li>per-player list bounded and de-duplicated ({@link ReturnLinks}), broken links are removed when found;</li>
 *   <li>no log line per portal use, no extra library (Fabric data attachments instead of Balm).</li>
 * </ul>
 * Server-only: vanilla clients can join. Players only (owner decision 2026-12-11).
 */
public final class SmartReturn {
    /** The ways back of a player; saved with the player and kept on death. */
    public static final AttachmentType<ReturnLinks> LINKS = AttachmentRegistry.create(TruePortals.id("return_links"),
            builder -> builder.persistent(ReturnLinks.CODEC).copyOnDeath());

    /** A player is leaving through a portal: where from, and into which dimension. */
    private record Departure(ResourceKey<Level> from, BlockPos originPortal, ResourceKey<Level> to) {
    }

    /** Filled when vanilla picks the exit portal, read right after the dimension change. Server thread only. */
    private static final Map<UUID, Departure> DEPARTURES = new HashMap<>();

    private SmartReturn() {
    }

    public static void register() {
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(SmartReturn::afterChangeLevel);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> DEPARTURES.remove(handler.getPlayer().getUUID()));
    }

    /**
     * Called by the nether portal when it looks for the exit portal in {@code target}. Returns the remembered origin
     * portal if this player arrived through the portal he is standing in and that origin still exists; otherwise
     * vanilla's choice.
     */
    public static Optional<BlockPos> chooseExit(ServerLevel target, Entity entity, Optional<BlockPos> vanillaChoice) {
        if (!(entity instanceof ServerPlayer player) || !TruePortals.config().smartReturn()) {
            return vanillaChoice;
        }
        BlockPos entry = entryPosition(player);
        DEPARTURES.put(player.getUUID(), new Departure(player.level().dimension(), entry, target.dimension()));
        Optional<BlockPos> origin = findOrigin(player, player.level().dimension(), entry, target);
        return origin.isPresent() ? origin : vanillaChoice;
    }

    /**
     * The remembered origin portal for a player standing at {@code entry} in {@code from} who travels into
     * {@code target}, if it still exists. A link whose origin portal is gone is removed.
     */
    public static Optional<BlockPos> findOrigin(ServerPlayer player, ResourceKey<Level> from, BlockPos entry, ServerLevel target) {
        ReturnLinks links = player.getAttachedOrElse(LINKS, ReturnLinks.EMPTY);
        Optional<ReturnLink> link = links.find(key(from), entry.getX(), entry.getY(), entry.getZ(), key(target.dimension()));
        if (link.isEmpty()) {
            return Optional.empty();
        }
        BlockPos origin = BlockPos.of(link.get().originPos());
        if (target.getBlockState(origin).is(Blocks.NETHER_PORTAL)) {
            return Optional.of(origin);
        }
        player.setAttached(LINKS, links.without(link.get()));
        return Optional.empty();
    }

    /** Remembers "this arrival portal leads back to that origin portal" for the player. */
    public static void remember(ServerPlayer player, ServerLevel arrivalLevel, BlockPos arrivalPos, ResourceKey<Level> originLevel,
                                BlockPos originPortal) {
        Optional<PortalBox> box = PortalBox.find((x, y, z) -> arrivalLevel.getBlockState(new BlockPos(x, y, z)).is(Blocks.NETHER_PORTAL),
                arrivalPos.getX(), arrivalPos.getY(), arrivalPos.getZ());
        if (box.isEmpty()) {
            return;
        }
        PortalBox b = box.get();
        ReturnLink link = new ReturnLink(key(arrivalLevel.dimension()), b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ(),
                key(originLevel), originPortal.asLong());
        player.setAttached(LINKS, player.getAttachedOrElse(LINKS, ReturnLinks.EMPTY).with(link));
    }

    private static void afterChangeLevel(ServerPlayer player, ServerLevel origin, ServerLevel destination) {
        Departure departure = DEPARTURES.remove(player.getUUID());
        if (departure == null || !TruePortals.config().smartReturn()
                || departure.from() != origin.dimension() || departure.to() != destination.dimension()) {
            return;
        }
        BlockPos feet = player.blockPosition();
        BlockPos arrival = destination.getBlockState(feet).is(Blocks.NETHER_PORTAL) ? feet : feet.above();
        remember(player, destination, arrival, origin.dimension(), departure.originPortal());
    }

    /** The portal block the player stepped into (falls back to his feet). */
    private static BlockPos entryPosition(ServerPlayer player) {
        if (player.portalProcess != null && player.portalProcess.getEntryPosition() != null) {
            return player.portalProcess.getEntryPosition().immutable();
        }
        return player.blockPosition();
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}
