package net.mavenmc.timber.fell;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Remembers the logs of trees that are being shifted down. As the tree sinks, its remaining logs move away
 * from the leaves and would no longer pass the natural-tree check; a tree that started shifting keeps
 * shifting until its last log. In memory only; entries expire after {@link #EXPIRY_TICKS}.
 */
final class ShiftingTrees {
    static final long EXPIRY_TICKS = 20L * 60 * 10;
    private static final Map<Key, Long> LOGS = new HashMap<>();

    private record Key(ResourceKey<Level> dimension, long pos) {
    }

    private ShiftingTrees() {
    }

    static boolean contains(Level level, BlockPos pos, long gameTime) {
        Long expiry = LOGS.get(new Key(level.dimension(), pos.asLong()));
        return expiry != null && expiry > gameTime;
    }

    static void remember(Level level, Iterable<BlockPos> logs, long gameTime) {
        cleanup(gameTime);
        for (BlockPos pos : logs) {
            LOGS.put(new Key(level.dimension(), pos.asLong()), gameTime + EXPIRY_TICKS);
        }
    }

    static void forget(Level level, BlockPos pos) {
        LOGS.remove(new Key(level.dimension(), pos.asLong()));
    }

    private static void cleanup(long gameTime) {
        for (Iterator<Long> it = LOGS.values().iterator(); it.hasNext(); ) {
            if (it.next() <= gameTime) {
                it.remove();
            }
        }
    }
}
