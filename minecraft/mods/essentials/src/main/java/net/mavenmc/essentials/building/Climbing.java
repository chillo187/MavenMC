package net.mavenmc.essentials.building;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/** Free ladders, climbable chains and extending both downwards (package B2). */
public final class Climbing {
    /** How far down a ladder or chain is followed to find the end. */
    private static final int MAX_EXTEND = 64;

    private Climbing() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(Climbing::use);
    }

    /** A chain standing upright (axis Y). */
    public static boolean isVerticalChain(BlockState state) {
        return state.getBlock() instanceof ChainBlock && state.getValue(BlockStateProperties.AXIS) == Direction.Axis.Y;
    }

    /**
     * Whether a ladder without a wall behind it may stay: on a block with a solid top, on a ladder with the same facing, or
     * hanging under one.
     */
    public static boolean freeLadderHolds(BlockState ladder, LevelReader level, BlockPos pos) {
        if (!BuildRules.current().freeLadders()) {
            return false;
        }
        Direction facing = ladder.getValue(LadderBlock.FACING);
        BlockState above = level.getBlockState(pos.above());
        BlockState below = level.getBlockState(pos.below());
        return isLadder(above, facing) || isLadder(below, facing) || below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    private static boolean isLadder(BlockState state, Direction facing) {
        return state.getBlock() instanceof LadderBlock && state.getValue(LadderBlock.FACING) == facing;
    }

    /** Shift + right click with ladders or chains on a ladder or upright chain: the next one goes to the free end below. */
    public static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        BlockState clicked = level.getBlockState(hit.getBlockPos());
        if (!BuildRules.current().extendDownward() || !player.isSecondaryUseActive() || player.isSpectator()
                || held.isEmpty() || held.getItem() != clicked.getBlock().asItem()
                || !(clicked.getBlock() instanceof LadderBlock || isVerticalChain(clicked))) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        for (int i = 0; i < MAX_EXTEND; i++) {
            pos = pos.below();
            BlockState there = level.getBlockState(pos);
            if (there.is(clicked.getBlock()) && there.getValues().equals(clicked.getValues())) {
                continue;
            }
            if (!there.canBeReplaced() || !level.isInWorldBounds(pos) || !player.mayBuild() || !level.mayInteract(player, pos)) {
                return InteractionResult.FAIL;
            }
            BlockState placed = clicked.trySetValue(BlockStateProperties.WATERLOGGED, there.getFluidState().is(Fluids.WATER));
            if (!placed.canSurvive(level, pos)) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, placed);
                held.consume(1, player);
                var sound = placed.getSoundType();
                level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }
}
