package net.mavenmc.enchanting.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.enchanting.table.Experience;
import net.mavenmc.enchanting.table.Reroll;
import net.mavenmc.enchanting.table.TableItems;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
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
        player.getAbilities().instabuild = false;
        BlockPos table = helper.absolutePos(new BlockPos(1, 1, 1));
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

    private static TableItems tableItems(GameTestHelper helper) {
        BlockEntity table = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
        check(table instanceof TableItemsHolder, "enchanting table has no kept slots");
        return ((TableItemsHolder) table).trueEnchanting$items();
    }
}
