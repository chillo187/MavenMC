package net.mavenmc.portals.frequency;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.mavenmc.portals.link.ExitTurn;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.lying.LyingTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Portal frequencies (TP8b, owner idea 2026-12-12): a 4-digit code set in the portal editor. Two portals with the same
 * code are linked wherever they are, in any dimension and without the nether scale; this beats colour, Smart Return and
 * fixed links. A code belongs to at most two portals. A portal whose code has no counterpart does not teleport and tells
 * the player so. The list is short (two portals per code at most) and only read when something steps into a portal
 * with a code, so a plain list is enough.
 */
public final class Frequencies {
    /** Result of setting a code. */
    public enum Result { SET, CLEARED, IN_USE, NO_PORTAL }

    /** "No counterpart" is told at most this often per player while he stands in the portal. */
    private static final long MESSAGE_TICKS = 60;
    private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();

    private Frequencies() {
    }

    /** The portal (box) at this block, upright or lying, or empty. */
    public static Optional<PortalBox> box(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof NetherPortalBlock)) {
            return Optional.empty();
        }
        Block block = state.getBlock();
        return PortalBox.find((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).is(block), pos.getX(), pos.getY(), pos.getZ());
    }

    /** The frequency entry of the portal at this block. */
    public static Optional<FrequencyEntry> of(ServerLevel level, BlockPos pos) {
        Optional<PortalBox> box = box(level, pos);
        if (box.isEmpty()) {
            return Optional.empty();
        }
        String dim = key(level.dimension());
        return FrequencyData.get(level.getServer()).entries().stream().filter(e -> e.isPortal(dim, box.get())).findFirst();
    }

    /** The other portal with the same code (only one that still exists). */
    public static Optional<FrequencyEntry> partner(ServerLevel level, FrequencyEntry own) {
        for (FrequencyEntry entry : FrequencyData.get(level.getServer()).entries()) {
            if (entry.code() == own.code() && !entry.equals(own) && exists(level, entry)) {
                return Optional.of(entry);
            }
        }
        return Optional.empty();
    }

    /** Sets ({@code code} 0–9999) or removes ({@code code} &lt; 0) the code of the portal at this block. */
    public static Result set(ServerLevel level, BlockPos pos, int code) {
        Optional<PortalBox> box = box(level, pos);
        if (box.isEmpty() || code > FrequencyEntry.MAX) {
            return Result.NO_PORTAL;
        }
        FrequencyData data = FrequencyData.get(level.getServer());
        List<FrequencyEntry> entries = data.entries();
        String dim = key(level.dimension());
        entries.removeIf(e -> !exists(level, e));
        if (code >= 0) {
            long others = entries.stream().filter(e -> e.code() == code && !e.isPortal(dim, box.get())).count();
            if (others >= 2) {
                data.setDirty();
                return Result.IN_USE;
            }
        }
        entries.removeIf(e -> e.isPortal(dim, box.get()));
        if (code >= 0) {
            entries.add(new FrequencyEntry(code, dim, box.get(), pos.asLong()));
        }
        data.setDirty();
        return code >= 0 ? Result.SET : Result.CLEARED;
    }

    /**
     * Where an entity stepping into the portal at {@code pos} goes: empty if the portal has no code (normal travel),
     * otherwise a journey to the counterpart (with a {@code null} transition when there is none: no teleport).
     */
    public static Optional<Travel> travel(ServerLevel level, Entity entity, BlockPos pos) {
        Optional<FrequencyEntry> own = of(level, pos);
        if (own.isEmpty()) {
            return Optional.empty();
        }
        Optional<FrequencyEntry> partner = partner(level, own.get());
        if (partner.isEmpty()) {
            if (entity instanceof ServerPlayer player) {
                tellNoCounterpart(player, own.get().code());
            }
            return Optional.of(new Travel(null));
        }
        ServerLevel target = level.getServer().getLevel(dimension(partner.get().dimension()));
        BlockPos anchor = BlockPos.of(partner.get().anchor());
        target.getChunkAt(anchor);
        if (!(target.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
            // The counterpart was destroyed while its area was not loaded.
            FrequencyData data = FrequencyData.get(level.getServer());
            data.entries().remove(partner.get());
            data.setDirty();
            if (entity instanceof ServerPlayer player) {
                tellNoCounterpart(player, own.get().code());
            }
            return Optional.of(new Travel(null));
        }
        Vec3 arrival = LyingPortals.is(target.getBlockState(anchor))
                ? LyingTravel.besideLyingPortal(target, anchor)
                : LyingTravel.insideUprightPortal(target, anchor);
        TeleportTransition.PostTeleportTransition post = entity instanceof ServerPlayer
                ? TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
                : TeleportTransition.PLACE_PORTAL_TICKET;
        BlockState from = level.getBlockState(pos);
        BlockState to = target.getBlockState(anchor);
        return Optional.of(new Travel(new TeleportTransition(target, arrival, ExitTurn.motion(from, to, entity.getDeltaMovement()),
                ExitTurn.yaw(from, to, entity.getYRot()), entity.getXRot(), post)));
    }

    /** A journey by frequency; {@code transition} is {@code null} when the counterpart is missing (no teleport). */
    public record Travel(TeleportTransition transition) {
    }

    private static void tellNoCounterpart(ServerPlayer player, int code) {
        long now = player.level().getGameTime();
        Long last = LAST_MESSAGE.get(player.getUUID());
        if (last == null || now - last >= MESSAGE_TICKS || now < last) {
            if (LAST_MESSAGE.size() > 256) {
                LAST_MESSAGE.clear();
            }
            LAST_MESSAGE.put(player.getUUID(), now);
            player.sendOverlayMessage(Component.translatable("true_portals.frequency.no_counterpart", FrequencyEntry.format(code)));
        }
    }

    /** Whether the portal of the entry still exists (its anchor block is still a portal block). */
    private static boolean exists(ServerLevel any, FrequencyEntry entry) {
        ServerLevel level = any.getServer().getLevel(dimension(entry.dimension()));
        if (level == null) {
            return false;
        }
        BlockPos anchor = BlockPos.of(entry.anchor());
        return !level.isLoaded(anchor) || level.getBlockState(anchor).getBlock() instanceof NetherPortalBlock;
    }

    private static ResourceKey<Level> dimension(String id) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.parse(id));
    }

    private static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}
