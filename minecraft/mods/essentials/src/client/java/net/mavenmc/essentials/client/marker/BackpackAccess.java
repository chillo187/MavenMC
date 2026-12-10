package net.mavenmc.essentials.client.marker;

import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.backpacks.BackSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Optional True Backpacks integration: the worn backpack. Its classes are only touched when the mod is installed.
 */
final class BackpackAccess {
    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("true_backpacks");

    private BackpackAccess() {
    }

    /** The worn backpack, or an empty stack. */
    static ItemStack worn(Player player) {
        return LOADED ? Worn.get(player) : ItemStack.EMPTY;
    }

    /** Loaded only on the first call, so without True Backpacks its classes are never needed. */
    private static final class Worn {
        static ItemStack get(Player player) {
            return BackSlot.worn(player);
        }
    }
}
