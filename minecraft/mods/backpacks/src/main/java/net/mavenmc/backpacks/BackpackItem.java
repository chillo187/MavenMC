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
import net.minecraft.world.level.Level;

/** A backpack: its contents live in the item's container component; right-click opens it. */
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
            open(serverPlayer, hand);
        }
        return InteractionResult.SUCCESS;
    }

    /** Opens the backpack in the given hand (server side). */
    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof BackpackItem item)) {
            return;
        }
        BackpackTier tier = item.tier();
        int lockedSlot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(id, inventory,
                new BackpackContainer(stack, tier.slots()), tier.rows(), lockedSlot, stack, hand),
                Component.translatable(stack.getItem().getDescriptionId())));
    }

    /** Backpacks never go into shulker boxes, bundles or other container items (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
