package net.mavenmc.essentials.client.refill;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.RefillFromBackpackPayload;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Optional True Backpacks integration for auto refill: when the inventory has nothing, ask the server to move a stack
 * of the same item from the worn backpack into the empty hand slot (True Backpacks' own request, see its status file).
 * Its classes are only touched when the mod is installed here and on the server.
 */
final class BackpackRefill {
    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("true_backpacks");

    private BackpackRefill() {
    }

    /** Sends the request if it can work: the hand slot is empty and the worn backpack holds the same item. */
    static boolean request(Player player, int slot, ItemStack wanted) {
        return LOADED && player.getInventory().getItem(slot).isEmpty() && Access.request(player, slot, wanted);
    }

    /** Loaded only on the first call, so without True Backpacks its classes are never needed. */
    private static final class Access {
        static boolean request(Player player, int slot, ItemStack wanted) {
            if (!ClientPlayNetworking.canSend(RefillFromBackpackPayload.TYPE)) {
                return false;
            }
            NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
            BackSlot.worn(player).getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
            for (ItemStack stack : items) {
                if (ItemStack.isSameItemSameComponents(stack, wanted)) {
                    ClientPlayNetworking.send(new RefillFromBackpackPayload(slot, wanted.copyWithCount(1)));
                    return true;
                }
            }
            return false;
        }
    }
}
