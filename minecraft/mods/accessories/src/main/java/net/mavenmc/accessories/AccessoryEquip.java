package net.mavenmc.accessories;

import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Right click with an accessory in the hand puts it on, like vanilla armor (owner request 2026-12-10): into the
 * first free slot of its kind (rings: right hand, then left hand); if all are taken, it swaps with the first slot
 * that holds a different item and the old piece goes to the hand. Same item already worn everywhere: nothing
 * happens. Done on the server; the client only swings the arm. Uses Fabric's UseItemCallback, no mixin.
 */
public final class AccessoryEquip {
    private static Map<Item, Accessory> byItem;

    private AccessoryEquip() {
    }

    static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            Accessory accessory = find(player.getItemInHand(hand));
            if (accessory == null || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            return equip(player, hand, accessory) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        });
    }

    static Accessory find(ItemStack stack) {
        if (byItem == null) {
            Map<Item, Accessory> map = new IdentityHashMap<>();
            for (Accessory accessory : Accessory.values()) {
                map.put(AccessoryItems.get(accessory), accessory);
            }
            byItem = map;
        }
        return stack.isEmpty() ? null : byItem.get(stack.getItem());
    }

    /** Puts the held accessory on; true if something changed. */
    public static boolean equip(Player player, InteractionHand hand, Accessory accessory) {
        ItemStack held = player.getItemInHand(hand);
        List<TrinketInventory> inventories = new ArrayList<>();
        Map<String, Map<String, TrinketInventory>> groups = TrinketsApi.getAttachment(player).getInventory();
        for (String slotId : accessory.kind().slots()) {
            String[] parts = slotId.split("/");
            Map<String, TrinketInventory> group = groups.get(parts[0]);
            TrinketInventory inventory = group == null ? null : group.get(parts[1]);
            if (inventory != null) {
                inventories.add(inventory);
            }
        }
        for (TrinketInventory inventory : inventories) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                if (inventory.getItem(i).isEmpty()) {
                    inventory.setItem(i, held.split(1));
                    equipSound(player);
                    return true;
                }
            }
        }
        for (TrinketInventory inventory : inventories) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack worn = inventory.getItem(i);
                if (!ItemStack.isSameItemSameComponents(worn, held)) {
                    inventory.setItem(i, held.split(1));
                    if (held.isEmpty()) {
                        player.setItemInHand(hand, worn);
                    } else if (!player.getInventory().add(worn) && !worn.isEmpty()) {
                        net.minecraft.world.Containers.dropItemStack(player.level(), player.getX(), player.getY(),
                                player.getZ(), worn);
                    }
                    equipSound(player);
                    return true;
                }
            }
        }
        return false;
    }

    private static void equipSound(Player player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1, 1);
    }
}
