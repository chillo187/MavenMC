package net.mavenmc.backpacks;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;

/**
 * A backpack: its contents live in the item's container component. Right-click opens it, sneak + right-click puts
 * it on the back (owner decisions 2026-12-05).
 */
public class BackpackItem extends Item {
    private final BackpackTier tier;

    public BackpackItem(BackpackTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public BackpackTier tier() {
        return tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isSecondaryUseActive()) {
                BackSlot.equipFromHand(serverPlayer, hand);
            } else {
                open(serverPlayer, hand);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Right-click on a block places the backpack like a chest; sneak + right-click puts it on instead. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer serverPlayer) {
                BackSlot.equipFromHand(serverPlayer, context.getHand());
            }
            return InteractionResult.SUCCESS;
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.canPlace()) {
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer && context.getLevel() instanceof ServerLevel level) {
            ItemStack stack = context.getItemInHand();
            place(level, place.getClickedPos(), context.getHorizontalDirection().getOpposite(), stack);
            player.setItemInHand(context.getHand(), ItemStack.EMPTY);
        }
        return InteractionResult.SUCCESS;
    }

    /** Places a backpack item as a block facing the given direction (front towards it); the contents move along. */
    public static boolean place(ServerLevel level, BlockPos pos, Direction facing, ItemStack stack) {
        if (!(stack.getItem() instanceof BackpackItem item)) {
            return false;
        }
        BlockState state = BackpackBlocks.get(item.tier()).defaultBlockState().setValue(BackpackBlock.FACING, facing);
        if (!level.setBlock(pos, state, 3)) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof BackpackBlockEntity backpack) {
            backpack.fromItem(stack);
        }
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        return true;
    }

    /** Opens the backpack in the given hand (server side). */
    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int lockedSlot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        open(player, stack, lockedSlot, p -> !stack.isEmpty() && p.getItemInHand(hand) == stack);
    }

    /** Opens the backpack worn on the back (server side, key B). Returns false if none is worn. */
    public static boolean openWorn(ServerPlayer player) {
        ItemStack stack = BackSlot.worn(player);
        if (!(stack.getItem() instanceof BackpackItem)) {
            return false;
        }
        open(player, stack, -1, p -> !stack.isEmpty() && BackSlot.worn(p) == stack);
        return true;
    }

    private static void open(ServerPlayer player, ItemStack stack, int lockedSlot, java.util.function.Predicate<Player> stillThere) {
        if (!(stack.getItem() instanceof BackpackItem item)) {
            return;
        }
        BackpackTier tier = item.tier();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory,
                new BackpackContainer(stack, tier.slots()), tier.rows(), lockedSlot, stillThere),
                Component.translatable(stack.getItem().getDescriptionId())));
    }

    /** Hovering shows the contents as a slot grid, like the Shulker Box Tooltip mod (owner request 2026-12-07). */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new BackpackTooltip(
                stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY), tier.slots()));
    }

    /** Backpacks never go into shulker boxes, bundles or other container items (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
