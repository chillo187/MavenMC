package net.mavenmc.enchanting.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.enchanting.table.Experience;
import net.mavenmc.enchanting.table.Reroll;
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
}
