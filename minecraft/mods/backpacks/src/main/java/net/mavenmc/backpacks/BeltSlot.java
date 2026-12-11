package net.mavenmc.backpacks;

import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The Trinkets belt slot ({@code legs/belt}) the Tool Belt is worn in. True Accessories' belts use the same slot, so a
 * player wears one or the other (owner decision 2026-12-10).
 */
public final class BeltSlot {
    public static final String GROUP = "legs";
    public static final String SLOT = "belt";

    private BeltSlot() {
    }

    /** The belt slot inventory of a player, or {@code null} if Trinkets has not set it up (yet). */
    public static TrinketInventory inventory(Player player) {
        Map<String, Map<String, TrinketInventory>> groups = TrinketsApi.getAttachment(player).getInventory();
        Map<String, TrinketInventory> group = groups.get(GROUP);
        TrinketInventory inventory = group == null ? null : group.get(SLOT);
        return inventory == null || inventory.getContainerSize() == 0 ? null : inventory;
    }

    /** The worn belt, or an empty stack. */
    public static ItemStack worn(Player player) {
        TrinketInventory inventory = inventory(player);
        return inventory == null ? ItemStack.EMPTY : inventory.getItem(0);
    }

    /** Puts the tool belt in the hand into the belt slot; a worn belt goes into the hand. False without a belt slot. */
    public static boolean equipFromHand(Player player, InteractionHand hand) {
        TrinketInventory inventory = inventory(player);
        ItemStack held = player.getItemInHand(hand);
        if (inventory == null || !(held.getItem() instanceof ToolBeltItem)) {
            return false;
        }
        ItemStack previous = inventory.getItem(0);
        inventory.setItem(0, held);
        player.setItemInHand(hand, previous);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }
}
