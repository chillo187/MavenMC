package net.mavenmc.backpacks;

import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The Trinkets slot {@code chest/back} that holds the worn backpack (ADR-0018). */
public final class BackSlot {
    public static final String GROUP = "chest";
    public static final String SLOT = "back";

    private BackSlot() {
    }

    /** The back slot inventory of a player, or {@code null} if Trinkets has not set it up (yet). */
    public static TrinketInventory inventory(Player player) {
        Map<String, Map<String, TrinketInventory>> groups = TrinketsApi.getAttachment(player).getInventory();
        Map<String, TrinketInventory> group = groups.get(GROUP);
        TrinketInventory inventory = group == null ? null : group.get(SLOT);
        return inventory == null || inventory.getContainerSize() == 0 ? null : inventory;
    }

    /** The worn backpack, or an empty stack. */
    public static ItemStack worn(Player player) {
        TrinketInventory inventory = inventory(player);
        return inventory == null ? ItemStack.EMPTY : inventory.getItem(0);
    }

    /**
     * Puts the backpack in the hand on the back (server side). A backpack already on the back goes into the hand,
     * so the two swap. Returns false if the player has no back slot.
     */
    public static boolean equipFromHand(Player player, InteractionHand hand) {
        TrinketInventory inventory = inventory(player);
        ItemStack held = player.getItemInHand(hand);
        if (inventory == null || !(held.getItem() instanceof BackpackItem || held.getItem() instanceof QuiverItem)) {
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
