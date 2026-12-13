package net.mavenmc.enchanting.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.enchanting.table.Experience;
import net.mavenmc.enchanting.table.LevelChoice;
import net.mavenmc.enchanting.table.LevelChoiceHolder;
import net.mavenmc.enchanting.table.Reroll;
import net.mavenmc.enchanting.table.TableItems;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Server game tests for True Enchanting (default settings: reroll on, 1 lapis and 5 experience points). */
public final class TrueEnchantingGameTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** A survival player (mock players start with creative abilities) at an open enchanting table with a sword. */
    private static EnchantmentMenu openTable(GameTestHelper helper, ServerPlayer player, int lapis) {
        return openTable(helper, player, lapis, helper.absolutePos(new BlockPos(1, 1, 1)));
    }

    private static EnchantmentMenu openTable(GameTestHelper helper, ServerPlayer player, int lapis, BlockPos table) {
        player.getAbilities().instabuild = false;
        helper.getLevel().setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        // Stand next to the table: the menu is only valid within reach.
        player.setPos(table.getX() + 0.5, table.getY(), table.getZ() + 1.5);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new EnchantmentMenu(id, inventory,
                ContainerLevelAccess.create(helper.getLevel(), table)), Component.literal("table")));
        check(player.containerMenu instanceof EnchantmentMenu, "enchanting table did not open");
        EnchantmentMenu menu = (EnchantmentMenu) player.containerMenu;
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
        if (lapis > 0) {
            menu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, lapis));
        }
        check(Reroll.hasOffers(menu), "no offers for a diamond sword");
        return menu;
    }

    @GameTest
    public void rerollGivesNewOffersForLapisAndExperience(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.giveExperienceLevels(5);
        EnchantmentMenu menu = openTable(helper, player, 3);
        int seed = player.getEnchantmentSeed();
        long points = Experience.totalPoints(player.experienceLevel, player.experienceProgress);

        Reroll.Result result = Reroll.reroll(player);

        check(result == Reroll.Result.DONE, "reroll result " + result);
        check(player.getEnchantmentSeed() != seed, "seed unchanged");
        check(menu.getEnchantmentSeed() == player.getEnchantmentSeed(), "menu seed not updated: "
                + menu.getEnchantmentSeed() + " / " + player.getEnchantmentSeed());
        check(menu.getSlot(1).getItem().getCount() == 2, "lapis left: " + menu.getSlot(1).getItem().getCount());
        check(Experience.totalPoints(player.experienceLevel, player.experienceProgress) == points - 5, "experience not reduced by 5 points");
        check(Reroll.hasOffers(menu), "no offers after the reroll");
        helper.succeed();
    }

    @GameTest
    public void rerollNeedsLapisAndExperience(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.giveExperienceLevels(5);
        openTable(helper, player, 0);
        int seed = player.getEnchantmentSeed();
        check(Reroll.reroll(player) == Reroll.Result.NOT_ENOUGH_LAPIS, "rerolled without lapis");

        ServerPlayer poor = helper.makeMockServerPlayerInLevel();
        openTable(helper, poor, 3);
        check(Reroll.reroll(poor) == Reroll.Result.NOT_ENOUGH_XP, "rerolled without experience");
        check(player.getEnchantmentSeed() == seed, "seed changed although the reroll was refused");
        helper.succeed();
    }

    @GameTest
    public void rerollIsFreeInCreativeAndNeedsATable(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        check(Reroll.reroll(player) == Reroll.Result.NO_TABLE, "rerolled without an open table");
        EnchantmentMenu menu = openTable(helper, player, 0);
        player.getAbilities().instabuild = true;
        check(Reroll.reroll(player) == Reroll.Result.DONE, "creative reroll refused");
        check(menu.getSlot(1).getItem().isEmpty(), "lapis appeared");
        helper.succeed();
    }

    @GameTest
    public void itemsStayInTheTableAfterClosing(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        openTable(helper, player, 5);
        player.closeContainer();
        TableItems kept = tableItems(helper);
        check(kept.getItem(0).is(Items.DIAMOND_SWORD) && kept.getItem(1).getCount() == 5, "table did not keep its items: " + kept);
        check(!player.getInventory().contains(new ItemStack(Items.DIAMOND_SWORD)), "sword was given back to the player");

        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new EnchantmentMenu(id, inventory,
                ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(new BlockPos(1, 1, 1)))), Component.literal("table")));
        EnchantmentMenu again = (EnchantmentMenu) player.containerMenu;
        check(again.getSlot(0).getItem().is(Items.DIAMOND_SWORD), "reopened table is empty");
        check(Reroll.hasOffers(again), "no offers for the kept sword");
        helper.succeed();
    }

    @GameTest
    public void twoPlayersShareTheTableSlots(GameTestHelper helper) {
        ServerPlayer first = helper.makeMockServerPlayerInLevel();
        ServerPlayer second = helper.makeMockServerPlayerInLevel();
        EnchantmentMenu one = openTable(helper, first, 2);
        EnchantmentMenu two = openTable(helper, second, 2);
        one.getSlot(0).set(ItemStack.EMPTY);
        check(two.getSlot(0).getItem().isEmpty(), "second player still sees the sword (duplicate)");
        check(!Reroll.hasOffers(two), "second player still has offers");
        helper.succeed();
    }

    @GameTest
    public void breakingTheTableDropsTheKeptItems(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        openTable(helper, player, 4);
        player.closeContainer();
        helper.destroyBlock(new BlockPos(1, 1, 1));
        helper.assertItemEntityPresent(Items.DIAMOND_SWORD, new BlockPos(1, 1, 1), 2.0);
        helper.assertItemEntityPresent(Items.LAPIS_LAZULI, new BlockPos(1, 1, 1), 2.0);
        helper.succeed();
    }

    @GameTest
    public void rerollUsingTheLastLapisEmptiesTheKeptSlot(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.giveExperienceLevels(5);
        openTable(helper, player, 1);
        check(Reroll.reroll(player) == Reroll.Result.DONE, "reroll refused");
        player.closeContainer();
        check(tableItems(helper).getItem(1).isEmpty(), "used-up lapis still kept: " + tableItems(helper).getItem(1));
        helper.succeed();
    }

    private static String recompute(EnchantmentMenu menu) {
        LevelChoiceHolder holder = (LevelChoiceHolder) menu;
        holder.trueEnchanting$maxShelves().set(99);
        menu.slotsChanged(((net.mavenmc.enchanting.mixin.EnchantmentMenuAccessor) menu).trueEnchanting$enchantSlots());
        net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(1);
        StringBuilder vanilla = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            vanilla.append(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentCost(random, 2, 0, menu.getSlot(0).getItem())).append(',');
        }
        return java.util.Arrays.toString(menu.costs) + " handlerRan=" + (holder.trueEnchanting$maxShelves().get() != 99)
                + " vanilla0shelves=" + vanilla;
    }

    private static TableItems tableItemsAt(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getBlockEntity(pos) instanceof TableItemsHolder holder ? holder.trueEnchanting$items() : null;
    }

    private static TableItems tableItems(GameTestHelper helper) {
        BlockEntity table = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
        check(table instanceof TableItemsHolder, "enchanting table has no kept slots");
        return ((TableItemsHolder) table).trueEnchanting$items();
    }

    // ---- E3: level slider = how many bookshelves count ----

    @GameTest
    public void sliderSetsHowManyBookshelvesCount(GameTestHelper helper) {
        BlockPos table = helper.absolutePos(new BlockPos(2, 1, 2));
        int placed = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (placed++ == 15) {
                break;
            }
            helper.getLevel().setBlockAndUpdate(table.offset(offset), Blocks.BOOKSHELF.defaultBlockState());
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.giveExperienceLevels(30);
        EnchantmentMenu menu = openTable(helper, player, 3, table);
        LevelChoiceHolder holder = (LevelChoiceHolder) menu;
        check(holder.trueEnchanting$maxShelves().get() == 15, "max should be 15 shelves, is " + holder.trueEnchanting$maxShelves().get());
        check(holder.trueEnchanting$chosenShelves().get() == 0, "slider must start untouched (all shelves)");
        check(menu.costs[2] == 30, "untouched slider must give vanilla's 30, is " + menu.costs[2]);

        LevelChoice.choose(player, 0);
        check(holder.trueEnchanting$chosenShelves().get() == 1, "chosen count not stored");
        check(menu.costs[2] <= 8, "without shelves the third offer is at most 8, is " + java.util.Arrays.toString(menu.costs)
                + " chosen=" + holder.trueEnchanting$chosenShelves().get() + " max=" + holder.trueEnchanting$maxShelves().get()
                + " levelChoice=" + net.mavenmc.enchanting.TrueEnchanting.config().levelChoice()
                + " open=" + (player.containerMenu == menu) + " item=" + menu.getSlot(0).getItem()
                + " shelvesFor15=" + LevelChoice.shelvesForOffers(menu, 15)
                + " sameSlots=" + (((net.mavenmc.enchanting.mixin.EnchantmentMenuAccessor) menu).trueEnchanting$enchantSlots() == tableItemsAt(helper, table))
                + " afterSlotsChanged=" + recompute(menu));
        check(menu.costs[0] >= 1 && menu.costs[0] <= 3, "first offer without shelves: " + menu.costs[0]);

        LevelChoice.choose(player, 99);
        check(holder.trueEnchanting$chosenShelves().get() == 16, "count above the table's shelves not clamped");
        check(menu.costs[2] == 30, "all shelves again should give 30, is " + menu.costs[2]);
        LevelChoice.choose(player, -4);
        check(holder.trueEnchanting$chosenShelves().get() == 1, "negative count not clamped");

        // Enchanting uses the offers shown: first row, 1 level and 1 lapis like vanilla.
        check(menu.clickMenuButton(player, 0), "enchanting the first offer refused");
        check(menu.getSlot(0).getItem().isEnchanted(), "sword not enchanted");
        check(player.experienceLevel == 29, "first row should cost 1 level, levels now " + player.experienceLevel);
        helper.succeed();
    }

    // ---- E5: Enchanter Fix ----

    @GameTest
    public void decorationsDoNotBlockBookshelves(GameTestHelper helper) {
        BlockPos table = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos offset = new BlockPos(2, 0, 0);
        helper.getLevel().setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(table.offset(offset), Blocks.BOOKSHELF.defaultBlockState());
        BlockPos between = table.offset(1, 0, 0);

        helper.getLevel().setBlockAndUpdate(between, Blocks.OAK_FENCE.defaultBlockState());
        check(EnchantingTableBlock.isValidBookShelf(helper.getLevel(), table, offset), "a fence blocks the bookshelf");
        helper.getLevel().setBlockAndUpdate(between, Blocks.LANTERN.defaultBlockState());
        check(EnchantingTableBlock.isValidBookShelf(helper.getLevel(), table, offset), "a lantern blocks the bookshelf");
        helper.getLevel().setBlockAndUpdate(between, Blocks.STONE.defaultBlockState());
        check(!EnchantingTableBlock.isValidBookShelf(helper.getLevel(), table, offset), "a full stone block should still block");
        helper.getLevel().setBlockAndUpdate(between, Blocks.AIR.defaultBlockState());
        check(EnchantingTableBlock.isValidBookShelf(helper.getLevel(), table, offset), "air must not block (vanilla)");
        helper.succeed();
    }

    // ---- E4: grindstone disenchanting (default cost: 1 level per enchantment) ----

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static GrindstoneMenu openGrindstone(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, Blocks.GRINDSTONE.defaultBlockState());
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new GrindstoneMenu(id, inventory,
                ContainerLevelAccess.create(helper.getLevel(), pos)), Component.literal("grindstone")));
        check(player.containerMenu instanceof GrindstoneMenu, "grindstone did not open");
        return (GrindstoneMenu) player.containerMenu;
    }

    private static void take(GrindstoneMenu menu, ServerPlayer player) {
        Slot result = menu.getSlot(GrindstoneMenu.RESULT_SLOT);
        check(result.mayPickup(player), "result cannot be taken");
        ItemStack taken = result.remove(1);
        result.onTake(player, taken);
    }

    @GameTest
    public void grindstoneMovesAllEnchantmentsOntoABook(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        player.giveExperienceLevels(10);
        GrindstoneMenu menu = openGrindstone(helper, player);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(enchantment(helper, Enchantments.SHARPNESS), 3);
        sword.enchant(enchantment(helper, Enchantments.UNBREAKING), 2);
        sword.enchant(enchantment(helper, Enchantments.VANISHING_CURSE), 1);
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(new ItemStack(Items.BOOK, 2));

        ItemStack result = menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        ItemEnchantments stored = EnchantmentHelper.getEnchantmentsForCrafting(result);
        check(result.is(Items.ENCHANTED_BOOK), "result is not an enchanted book: " + result);
        check(stored.size() == 2 && stored.getLevel(enchantment(helper, Enchantments.SHARPNESS)) == 3
                && stored.getLevel(enchantment(helper, Enchantments.UNBREAKING)) == 2, "wrong enchantments on the book: " + stored);

        take(menu, player);
        ItemStack kept = menu.getSlot(0).getItem();
        ItemEnchantments left = EnchantmentHelper.getEnchantmentsForCrafting(kept);
        check(kept.is(Items.DIAMOND_SWORD), "sword was lost: " + kept);
        check(left.size() == 1 && left.getLevel(enchantment(helper, Enchantments.VANISHING_CURSE)) == 1, "curse should stay, rest go: " + left);
        check(menu.getSlot(1).getItem().getCount() == 1, "one book should be used");
        check(player.experienceLevel == 8, "2 levels should be charged, level now " + player.experienceLevel);
        helper.succeed();
    }

    @GameTest
    public void grindstoneSplitsOneEnchantmentOffABook(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        player.giveExperienceLevels(5);
        GrindstoneMenu menu = openGrindstone(helper, player);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.updateEnchantments(book, m -> {
            m.set(enchantment(helper, Enchantments.SHARPNESS), 4);
            m.set(enchantment(helper, Enchantments.MENDING), 1);
        });
        menu.getSlot(0).set(new ItemStack(Items.BOOK));
        menu.getSlot(1).set(book);

        ItemEnchantments moved = EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem());
        check(moved.size() == 1, "exactly one enchantment should move: " + moved);
        take(menu, player);
        ItemEnchantments left = EnchantmentHelper.getEnchantmentsForCrafting(menu.getSlot(1).getItem());
        check(left.size() == 1 && !left.keySet().containsAll(moved.keySet()), "source book should keep the other one: " + left);
        check(menu.getSlot(0).getItem().isEmpty(), "plain book should be used");
        check(player.experienceLevel == 4, "1 level should be charged");
        helper.succeed();
    }

    @GameTest
    public void grindstoneNeedsLevelsAndKeepsVanillaWithoutABook(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        GrindstoneMenu menu = openGrindstone(helper, player);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(enchantment(helper, Enchantments.SHARPNESS), 3);
        menu.getSlot(0).set(sword);
        menu.getSlot(1).set(new ItemStack(Items.BOOK));
        check(!menu.getSlot(GrindstoneMenu.RESULT_SLOT).mayPickup(player), "result taken without levels");
        check(menu.quickMoveStack(player, GrindstoneMenu.RESULT_SLOT).isEmpty(), "shift-click bypassed the cost");

        menu.getSlot(1).set(ItemStack.EMPTY);
        ItemStack vanilla = menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem();
        check(vanilla.is(Items.DIAMOND_SWORD) && !EnchantmentHelper.hasAnyEnchantments(vanilla), "vanilla grinding changed: " + vanilla);
        helper.succeed();
    }
}
