package net.mavenmc.backpacks;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A placed backpack (owner decisions 2026-12-05): right-click opens it, sneak + right-click with an empty hand takes it
 * back into the hand, mining it (any tool or the fist) puts it into the inventory. Contents stay with the backpack.
 */
public final class BackpackBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Outline of the model for a backpack facing north (front towards -z). */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(2.0, 0.0, 4.0, 14.0, 15.0, 12.0));

    private final BackpackDesign design;

    public BackpackBlock(BackpackDesign design, Properties properties) {
        super(properties);
        this.design = design;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public BackpackDesign design() {
        return design;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BackpackBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof BackpackBlockEntity backpack) {
            if (player.isSecondaryUseActive()) {
                pickUp(serverPlayer, backpack);
            } else {
                open(serverPlayer, backpack);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens a placed backpack (server side). */
    public static void open(ServerPlayer player, BackpackBlockEntity backpack) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory, backpack, backpack, -1,
                p2 -> backpack.stillValid(p2)), backpack.displayName()));
        if (player.containerMenu instanceof BackpackMenu menu) {
            menu.setReopen(() -> open(player, backpack));
        }
    }

    /** Sneak + right-click with an empty hand: the backpack with its contents goes into the main hand. */
    public static void pickUp(ServerPlayer player, BackpackBlockEntity backpack) {
        Level level = backpack.getLevel();
        BlockPos pos = backpack.getBlockPos();
        ItemStack item = backpack.takeAsItem();
        level.removeBlock(pos, false);
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, item);
        } else if (!player.getInventory().add(item)) {
            Block.popResource(level, pos, item);
        }
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** Mining by a player puts the backpack (with contents) into the inventory instead of dropping it. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player instanceof ServerPlayer && level.getBlockEntity(pos) instanceof BackpackBlockEntity backpack) {
            ItemStack item = backpack.takeAsItem();
            if (!player.getInventory().add(item)) {
                Block.popResource(level, pos, item);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(BackpackItems.get(design));
    }
}
