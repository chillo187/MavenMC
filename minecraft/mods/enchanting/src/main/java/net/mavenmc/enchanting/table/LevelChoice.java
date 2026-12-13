package net.mavenmc.enchanting.table;

import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.mixin.EnchantmentMenuAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.EnchantmentMenu;

/**
 * Choosing the enchanting level with a slider (spec 3.2, owner decision 2026-12-13): the slider sets how many of
 * the bookshelves around the table count, from 0 to all. Vanilla then computes all three offers exactly as with
 * that many bookshelves – the same as covering shelves with torches, without building. Costs, the random
 * enchantments and the hints stay vanilla; with the slider at the right end the table is plain vanilla.
 */
public final class LevelChoice {
    /** Vanilla counts at most 15 bookshelves. */
    public static final int MAX_SHELVES = 15;

    private LevelChoice() {
    }

    public static int clamp(int shelves, int max) {
        return Math.max(0, Math.min(Math.min(MAX_SHELVES, max), shelves));
    }

    /** The player moved the slider (server side, validated). */
    public static void choose(ServerPlayer player, int shelves) {
        if (!TrueEnchanting.config().levelChoice()) {
            return;
        }
        if (player.containerMenu instanceof EnchantmentMenu menu && menu.stillValid(player)) {
            LevelChoiceHolder holder = (LevelChoiceHolder) menu;
            holder.trueEnchanting$chosenShelves().set(clamp(shelves, holder.trueEnchanting$maxShelves().get()) + 1);
            menu.slotsChanged(((EnchantmentMenuAccessor) menu).trueEnchanting$enchantSlots());
        }
    }

    /**
     * Called inside vanilla's offer computation with the bookshelves vanilla counted: remembers the maximum and
     * returns the count vanilla should use for the offers.
     */
    public static int shelvesForOffers(EnchantmentMenu menu, int counted) {
        LevelChoiceHolder holder = (LevelChoiceHolder) menu;
        int max = clamp(counted, MAX_SHELVES);
        holder.trueEnchanting$maxShelves().set(max);
        int chosen = holder.trueEnchanting$chosenShelves().get();
        if (!TrueEnchanting.config().levelChoice() || chosen <= 0) {
            return counted;
        }
        return clamp(chosen - 1, max);
    }
}
