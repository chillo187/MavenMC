package net.mavenmc.portals.destination;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.label.PortalLabel;
import net.mavenmc.portals.label.PortalLabelData;
import net.mavenmc.portals.link.ExitTurn;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.lying.LyingTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Portal destinations chosen in the designer (TP5a place, TP6a network). A place portal takes everything that steps in
 * to fixed coordinates in any dimension. A hub (network) takes nobody by itself: a player who stands in it long enough
 * to travel gets a list of its targets (named portals and places) and picks one (owner decision A: pick on entry; B: the
 * list is put together by hand). A place or network destination beats a frequency, which beats the standard travel.
 */
public final class Destinations {
    /** A hub's target list is offered again at most this often while the player stands in it. */
    private static final long OFFER_TICKS = 100;
    private static final Map<UUID, Long> OFFERED = new HashMap<>();

    private Destinations() {
    }

    /** The place or network destination of the portal at this block (a destroyed portal's entry is dropped). */
    public static Optional<DestinationEntry> of(ServerLevel level, BlockPos pos) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return Optional.empty();
        }
        String dim = key(level.dimension());
        DestinationData data = DestinationData.get(level.getServer());
        for (DestinationEntry entry : new ArrayList<>(data.entries())) {
            if (!entry.dimension().equals(dim) || !entry.box().overlaps(box.get())) {
                continue;
            }
            BlockPos anchor = BlockPos.of(entry.anchor());
            if (level.isLoaded(anchor) && !(level.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
                data.entries().remove(entry);
                data.setDirty();
                continue;
            }
            return Optional.of(entry);
        }
        return Optional.empty();
    }

    /** The mode shown in the designer. */
    public static DestinationMode mode(ServerLevel level, BlockPos pos) {
        Optional<DestinationEntry> entry = of(level, pos);
        if (entry.isPresent()) {
            return entry.get().destinationMode();
        }
        return Frequencies.of(level, pos).isPresent() ? DestinationMode.FREQUENCY : DestinationMode.STANDARD;
    }

    /** Back to the standard travel: removes a place, network and frequency. */
    public static boolean setStandard(ServerLevel level, BlockPos pos) {
        if (Frequencies.box(level, pos).isEmpty()) {
            return false;
        }
        remove(level, pos);
        Frequencies.set(level, pos, -1);
        return true;
    }

    /** A place destination (removes a frequency). */
    public static boolean setPlace(ServerLevel level, BlockPos pos, Target place) {
        if (place.portal() || dimension(level.getServer(), place.dimension()) == null) {
            return false;
        }
        return put(level, pos, DestinationMode.POSITION, Optional.of(place), List.of());
    }

    /** A hub with these targets (removes a frequency); at most {@link DestinationEntry#MAX_TARGETS}. */
    public static boolean setNetwork(ServerLevel level, BlockPos pos, List<Target> targets) {
        if (targets.size() > DestinationEntry.MAX_TARGETS) {
            return false;
        }
        for (Target target : targets) {
            if (dimension(level.getServer(), target.dimension()) == null) {
                return false;
            }
        }
        return put(level, pos, DestinationMode.NETWORK, Optional.empty(), List.copyOf(targets));
    }

    /** Removes a place or network destination (called when a frequency is set). */
    public static void remove(ServerLevel level, BlockPos pos) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return;
        }
        String dim = key(level.dimension());
        DestinationData data = DestinationData.get(level.getServer());
        if (data.entries().removeIf(e -> e.dimension().equals(dim) && e.box().overlaps(box.get()))) {
            data.setDirty();
        }
    }

    private static boolean put(ServerLevel level, BlockPos pos, DestinationMode mode, Optional<Target> place, List<Target> targets) {
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return false;
        }
        Frequencies.set(level, pos, -1);
        remove(level, pos);
        DestinationData data = DestinationData.get(level.getServer());
        data.entries().add(new DestinationEntry(key(level.dimension()), box.get(), pos.asLong(), mode.ordinal(), place, targets));
        data.setDirty();
        return true;
    }

    /**
     * Where something stepping into the portal at {@code pos} goes: empty for frequency or standard travel, else a place
     * journey, or no journey (null transition) for a hub – a player then gets the target list.
     */
    public static Optional<Frequencies.Travel> travel(ServerLevel level, Entity entity, BlockPos pos) {
        Optional<DestinationEntry> entry = of(level, pos);
        if (entry.isEmpty()) {
            return Frequencies.travel(level, entity, pos);
        }
        if (entry.get().destinationMode() == DestinationMode.POSITION && entry.get().place().isPresent()) {
            return Optional.of(new Frequencies.Travel(toPlace(level.getServer(), entity, entry.get().place().get())));
        }
        if (entry.get().destinationMode() == DestinationMode.NETWORK && entity instanceof ServerPlayer player) {
            offer(player, entry.get());
        }
        return Optional.of(new Frequencies.Travel(null));
    }

    private static void offer(ServerPlayer player, DestinationEntry hub) {
        long now = player.level().getGameTime();
        Long last = OFFERED.get(player.getUUID());
        if (last != null && now - last < OFFER_TICKS && now >= last) {
            return;
        }
        if (OFFERED.size() > 256) {
            OFFERED.clear();
        }
        OFFERED.put(player.getUUID(), now);
        if (hub.targets().isEmpty()) {
            player.sendOverlayMessage(Component.translatable("true_portals.network.empty"));
            return;
        }
        List<Target> shown = new ArrayList<>();
        for (Target target : hub.targets()) {
            shown.add(withCurrentName(player.level().getServer(), target));
        }
        if (ServerPlayNetworking.canSend(player, HubOpenPayload.TYPE)) {
            ServerPlayNetworking.send(player, new HubOpenPayload(BlockPos.of(hub.anchor()), shown));
        }
    }

    /** The player picked target {@code index} of the hub at {@code hubPos}; checked: he stands at that hub. */
    public static boolean select(ServerPlayer player, BlockPos hubPos, int index) {
        ServerLevel level = player.level();
        if (!level.isLoaded(hubPos)) {
            return false;
        }
        Optional<DestinationEntry> hub = of(level, hubPos);
        if (hub.isEmpty() || hub.get().destinationMode() != DestinationMode.NETWORK || index < 0 || index >= hub.get().targets().size()) {
            return false;
        }
        PortalBox box = hub.get().box();
        Vec3 p = player.position();
        if (p.x < box.minX() - 1.5 || p.x > box.maxX() + 2.5 || p.y < box.minY() - 1.5 || p.y > box.maxY() + 2.5
                || p.z < box.minZ() - 1.5 || p.z > box.maxZ() + 2.5) {
            return false;
        }
        Target target = hub.get().targets().get(index);
        TeleportTransition transition = target.portal() ? toPortal(level.getServer(), player, target, level.getBlockState(hubPos))
                : toPlace(level.getServer(), player, target);
        if (transition == null) {
            player.sendOverlayMessage(Component.translatable("true_portals.network.target_missing"));
            return false;
        }
        OFFERED.remove(player.getUUID());
        player.teleport(transition);
        player.setPortalCooldown();
        return true;
    }

    /** Every portal with a name, as a possible hub target (sorted by name). */
    public static List<Target> namedPortals(MinecraftServer server) {
        List<Target> result = new ArrayList<>();
        for (PortalLabel label : PortalLabelData.get(server).labels()) {
            if (!label.name().isBlank()) {
                BlockPos anchor = BlockPos.of(label.anchor());
                result.add(new Target(label.name(), label.dimension(), anchor.getX(), anchor.getY(), anchor.getZ(), 0.0F, true));
            }
        }
        result.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        return result;
    }

    /** A portal target with its current name tag (the stored name if it has none now). */
    public static Target withCurrentName(MinecraftServer server, Target target) {
        if (!target.portal()) {
            return target;
        }
        BlockPos anchor = new BlockPos(target.x(), target.y(), target.z());
        for (PortalLabel label : PortalLabelData.get(server).labels()) {
            if (label.dimension().equals(target.dimension()) && label.box().contains(anchor.getX(), anchor.getY(), anchor.getZ())
                    && !label.name().isBlank()) {
                return new Target(label.name(), target.dimension(), target.x(), target.y(), target.z(), target.yaw(), true);
            }
        }
        return target;
    }

    private static TeleportTransition toPlace(MinecraftServer server, Entity entity, Target place) {
        ServerLevel target = dimension(server, place.dimension());
        if (target == null) {
            return null;
        }
        return new TeleportTransition(target, new Vec3(place.x() + 0.5, place.y(), place.z() + 0.5), Vec3.ZERO, place.yaw(),
                entity.getXRot(), post(entity));
    }

    private static TeleportTransition toPortal(MinecraftServer server, Entity entity, Target portal, BlockState from) {
        ServerLevel target = dimension(server, portal.dimension());
        if (target == null) {
            return null;
        }
        BlockPos anchor = new BlockPos(portal.x(), portal.y(), portal.z());
        target.getChunkAt(anchor);
        if (!(target.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
            return null;
        }
        Vec3 arrival = LyingPortals.is(target.getBlockState(anchor))
                ? LyingTravel.besideLyingPortal(target, anchor)
                : LyingTravel.insideUprightPortal(target, anchor);
        return new TeleportTransition(target, arrival, Vec3.ZERO, ExitTurn.yaw(from, target.getBlockState(anchor), entity.getYRot()),
                entity.getXRot(), post(entity));
    }

    private static TeleportTransition.PostTeleportTransition post(Entity entity) {
        return entity instanceof ServerPlayer
                ? TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
                : TeleportTransition.PLACE_PORTAL_TICKET;
    }

    static ServerLevel dimension(MinecraftServer server, String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, parsed));
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}
