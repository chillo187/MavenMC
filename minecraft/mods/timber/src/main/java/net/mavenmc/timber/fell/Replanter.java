package net.mavenmc.timber.fell;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plants a sapling of the same kind where the trunk stood (setting "replant"). The sapling is found by name:
 * {@code <wood>_log} → {@code <wood>_sapling} or {@code <wood>_propagule} (mangrove), {@code <wood>_stem} →
 * {@code <wood>_fungus}. Modded trees following this naming work too; otherwise nothing is planted.
 * 2x2 trunks get four saplings, so giant trees can grow again.
 *
 * <p>Planting happens one tick after felling: the chopped block is still being finished by the vanilla break
 * logic in the same tick, and a sapling placed there at once was lost (owner test 2026-12-02).
 */
public final class Replanter {
    private record Pending(ServerLevel level, BlockState log, List<BlockPos> trunkBase) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();

    private Replanter() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!PENDING.isEmpty()) {
                List<Pending> due = List.copyOf(PENDING);
                PENDING.clear();
                due.forEach(p -> plantNow(p.level(), p.log(), p.trunkBase()));
            }
        });
    }

    /** Plants at the end of the current server tick. */
    static void schedule(ServerLevel level, BlockState log, List<BlockPos> trunkBase) {
        PENDING.add(new Pending(level, log, List.copyOf(trunkBase)));
    }

    /** Plants saplings now (also used by game tests). */
    public static void plantNow(ServerLevel level, BlockState log, List<BlockPos> trunkBase) {
        Optional<Block> sapling = saplingFor(log.getBlock());
        if (sapling.isEmpty()) {
            return;
        }
        BlockState state = sapling.get().defaultBlockState();
        for (BlockPos pos : trunkBase) {
            if (level.getBlockState(pos).canBeReplaced() && state.canSurvive(level, pos)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        }
    }

    static Optional<Block> saplingFor(Block log) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(log);
        String path = id.getPath();
        List<String> candidates;
        if (path.endsWith("_log")) {
            String wood = path.substring(0, path.length() - "_log".length());
            candidates = List.of(wood + "_sapling", wood + "_propagule");
        } else if (path.endsWith("_stem")) {
            candidates = List.of(path.substring(0, path.length() - "_stem".length()) + "_fungus");
        } else {
            return Optional.empty();
        }
        for (String candidate : candidates) {
            Optional<Block> block = BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), candidate));
            if (block.isPresent()) {
                return block;
            }
        }
        return Optional.empty();
    }
}
