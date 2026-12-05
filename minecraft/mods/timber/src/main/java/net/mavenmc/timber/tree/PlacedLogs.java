package net.mavenmc.timber.tree;

import com.mojang.serialization.Codec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Remembers which logs were placed by players (spec T4), per chunk, saved with the world through the Fabric
 * Data Attachment API (ADR-0011). Only positions are stored; an entry is removed when the log is broken.
 */
public final class PlacedLogs {
    private static final Codec<Set<Long>> CODEC = Codec.LONG.listOf().xmap(HashSet::new, List::copyOf);
    public static final AttachmentType<Set<Long>> TYPE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("true_timber", "placed_logs"),
            builder -> builder.persistent(CODEC));

    private PlacedLogs() {
    }

    /** Loads the class so the attachment type is registered during mod initialization. */
    public static void initialize() {
    }

    public static boolean contains(ServerLevel level, BlockPos pos) {
        Set<Long> set = target(level, pos).getAttached(TYPE);
        return set != null && set.contains(pos.asLong());
    }

    public static void add(ServerLevel level, BlockPos pos) {
        update(level, pos, true);
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        update(level, pos, false);
    }

    private static void update(ServerLevel level, BlockPos pos, boolean add) {
        AttachmentTarget chunk = target(level, pos);
        Set<Long> current = chunk.getAttached(TYPE);
        if (add == (current != null && current.contains(pos.asLong()))) {
            return;
        }
        Set<Long> updated = current == null ? new HashSet<>() : new HashSet<>(current);
        if (add) {
            updated.add(pos.asLong());
        } else {
            updated.remove(pos.asLong());
        }
        if (updated.isEmpty()) {
            chunk.removeAttached(TYPE);
        } else {
            chunk.setAttached(TYPE, updated);
        }
    }

    private static AttachmentTarget target(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        // Fabric API implements AttachmentTarget on chunks at runtime (interface injection).
        return (AttachmentTarget) (Object) chunk;
    }
}
