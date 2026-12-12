package net.mavenmc.enchanting.table;

import java.util.List;
import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.mixin.EnchantmentMenuAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.IdMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;

/**
 * Choosing the level of the third enchanting table offer with a slider (spec 3.2, owner variant a after the
 * Enchanter of Enhanced Enchanting): the player picks the level, the enchantments stay random like a vanilla
 * offer of that level, costs stay those of the third vanilla row. The range is what vanilla's third row can
 * reach with the bookshelves around the table.
 */
public final class LevelChoice {
    /** The third row needs at least level 3 in vanilla. */
    public static final int MIN_LEVEL = 3;
    public static final int MAX_LEVEL = 30;

    private LevelChoice() {
    }

    /** The highest level vanilla's third row can show with this many bookshelves (at most 30). */
    public static int maxLevel(int bookshelves) {
        int shelves = Math.max(0, Math.min(15, bookshelves));
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, Math.max(8 + shelves / 2 + shelves, shelves * 2)));
    }

    public static int clamp(int level, int max) {
        return Math.max(MIN_LEVEL, Math.min(max, level));
    }

    public static int bookshelves(Level level, BlockPos table) {
        int count = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) {
                count++;
            }
        }
        return count;
    }

    /** The player moved the slider (server side, validated). */
    public static void choose(ServerPlayer player, int level) {
        if (!TrueEnchanting.config().levelChoice()) {
            return;
        }
        if (player.containerMenu instanceof EnchantmentMenu menu && menu.stillValid(player)) {
            LevelChoiceHolder holder = (LevelChoiceHolder) menu;
            holder.trueEnchanting$chosenLevel().set(clamp(level, Math.max(MIN_LEVEL, holder.trueEnchanting$maxLevel().get())));
            menu.slotsChanged(((EnchantmentMenuAccessor) menu).trueEnchanting$enchantSlots());
        }
    }

    /**
     * After vanilla computed the offers (server): remembers the table's maximum and, when the player chose a
     * level, replaces the third offer by one of exactly that level.
     */
    public static void afterOffers(EnchantmentMenu menu, Level level, BlockPos table) {
        LevelChoiceHolder holder = (LevelChoiceHolder) menu;
        int max = maxLevel(bookshelves(level, table));
        holder.trueEnchanting$maxLevel().set(max);
        int chosen = holder.trueEnchanting$chosenLevel().get();
        if (!TrueEnchanting.config().levelChoice() || chosen <= 0 || menu.costs[0] <= 0) {
            return;
        }
        EnchantmentMenuAccessor access = (EnchantmentMenuAccessor) menu;
        ItemStack item = access.trueEnchanting$enchantSlots().getItem(0);
        int cost = clamp(chosen, max);
        List<EnchantmentInstance> list = access.trueEnchanting$getEnchantmentList(level.registryAccess(), item, 2, cost);
        if (list == null || list.isEmpty()) {
            menu.costs[2] = 0;
            menu.enchantClue[2] = -1;
            menu.levelClue[2] = -1;
        } else {
            IdMap<Holder<Enchantment>> ids = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
            EnchantmentInstance hint = list.get(access.trueEnchanting$random().nextInt(list.size()));
            menu.costs[2] = cost;
            menu.enchantClue[2] = ids.getId(hint.enchantment());
            menu.levelClue[2] = hint.level();
        }
    }
}
