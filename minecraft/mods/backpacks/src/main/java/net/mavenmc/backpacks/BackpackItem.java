package net.mavenmc.backpacks;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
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

    /** Sneak + right-click on a block also puts the backpack on (placing as a block follows in B2). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && player.isSecondaryUseActive()) {
            if (player instanceof ServerPlayer serverPlayer) {
                BackSlot.equipFromHand(serverPlayer, context.getHand());
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** Opens the backpack in the given hand (server side). */
    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int lockedSlot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        open(player, stack, lockedSlot, p -> p.getItemInHand(hand) == stack);
    }

    /** Opens the backpack worn on the back (server side, key B). Returns false if none is worn. */
    public static boolean openWorn(ServerPlayer player) {
        ItemStack stack = BackSlot.worn(player);
        if (!(stack.getItem() instanceof BackpackItem)) {
            return false;
        }
        open(player, stack, -1, p -> BackSlot.worn(p) == stack);
        return true;
    }

    private static void open(ServerPlayer player, ItemStack stack, int lockedSlot, java.util.function.Predicate<Player> stillThere) {
        if (!(stack.getItem() instanceof BackpackItem item)) {
            return;
        }
        BackpackTier tier = item.tier();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory,
                new BackpackContainer(stack, tier.slots()), tier.rows(), lockedSlot, stack, stillThere),
                Component.translatable(stack.getItem().getDescriptionId())));
    }

    /** Backpacks never go into shulker boxes, bundles or other container items (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
