package net.mavenmc.enchanting.effect;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Vein Miner (spec 3.5 #12): breaking an ore while sneaking also mines up to 4/8/12 connected ores of the same
 * kind. Each block is mined like a normal break by the player (drops, Fortune, experience, one durability each),
 * and it stops when the pickaxe breaks.
 */
public final class VeinMiner {
    /** Set while the extra blocks are mined, so they do not start veins of their own. */
    private static boolean mining;

    private VeinMiner() {
    }

    /** Fabric block break event (after the first ore was broken). */
    public static void afterBreak(Level level, Player player, BlockPos pos, BlockState broken) {
        if (mining || level.isClientSide() || !player.isShiftKeyDown() || !(player instanceof ServerPlayer server)
                || !broken.is(ConventionalBlockTags.ORES)) {
            return;
        }
        int veinLevel = TrueEnchantments.level(player.getMainHandItem(), TrueEnchantments.VEIN_MINER);
        if (veinLevel <= 0) {
            return;
        }
        mining = true;
        try {
            for (BlockPos ore : connected(level, pos, broken.getBlock(), veinLevel * EffectMath.VEIN_BLOCKS_PER_LEVEL)) {
                if (TrueEnchantments.level(player.getMainHandItem(), TrueEnchantments.VEIN_MINER) <= 0) {
                    break;
                }
                server.gameMode.destroyBlock(ore);
            }
        } finally {
            mining = false;
        }
    }

    /** Up to {@code limit} blocks of this kind touching the start (also diagonally), nearest first. */
    public static List<BlockPos> connected(Level level, BlockPos start, Block block, int limit) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && found.size() < limit) {
            BlockPos current = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                BlockPos candidate = next.immutable();
                if (found.size() < limit && seen.add(candidate) && level.getBlockState(candidate).is(block)) {
                    found.add(candidate);
                    queue.add(candidate);
                }
            }
        }
        return found;
    }
}
