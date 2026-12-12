package net.mavenmc.portals.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which blocks the editor offers as portal frame (owner decision 2026-12-12, A): only full, solid cubes without contents
 * – no slabs, doors, liquids, falling blocks (sand would fall out of the frame) or blocks with a block entity (chests,
 * furnaces: nothing can get lost). The same check runs on client (block list) and server (validation).
 */
public final class FrameBlocks {
    private FrameBlocks() {
    }

    public static boolean allowed(Block block) {
        if (block == Blocks.AIR || block.asItem() == Items.AIR || block instanceof EntityBlock || block instanceof FallingBlock
                || block instanceof LiquidBlock || block instanceof NetherPortalBlock) {
            return false;
        }
        BlockState state = block.defaultBlockState();
        return Block.isShapeFullBlock(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO))
                && Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }
}
