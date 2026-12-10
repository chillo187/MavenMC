package net.mavenmc.backpacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Quiver item: right-click opens its 3 x 3 arrow inventory; sneak + right-click puts it on the back. */
public class QuiverItem extends Item {
    public QuiverItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isSecondaryUseActive()) {
                BackSlot.equipFromHand(serverPlayer, hand);
            } else {
                ItemStack stack = player.getItemInHand(hand);
                int locked = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
                QuiverMenu.open(serverPlayer, stack, changed -> { }, locked, p -> p.getItemInHand(hand) == stack);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Quivers never go into shulker boxes, bundles or backpacks (no nesting). */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
