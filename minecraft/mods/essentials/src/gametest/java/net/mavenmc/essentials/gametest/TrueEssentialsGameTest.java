package net.mavenmc.essentials.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.essentials.inventory.InventoryAction;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.inventory.InventoryActions;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.slf4j.LoggerFactory;

/** Server game tests for sorting and transferring (package E1). */
public final class TrueEssentialsGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expect(ItemStack stack, Item item, int count, String where) {
        check(stack.is(item) && stack.getCount() == count, where + " holds " + stack);
    }

    private static SimpleContainer openChest(ServerPlayer player) {
        SimpleContainer chest = new SimpleContainer(27);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, chest),
                Component.translatable("container.chest")));
        check(player.containerMenu instanceof ChestMenu, "chest did not open");
        return chest;
    }

    private static void perform(ServerPlayer player, InventoryAction action, boolean playerSide, boolean hotbar,
                                List<Integer> order) {
        InventoryActions.perform(player, new InventoryActionPayload(player.containerMenu.containerId, action, playerSide, hotbar, order));
    }

    @GameTest
    public void sortsTheChestInTheRequestedOrder(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = openChest(player);
        chest.setItem(2, new ItemStack(Items.STONE, 40));
        chest.setItem(5, new ItemStack(Items.DIRT, 10));
        chest.setItem(9, new ItemStack(Items.STONE, 40));
        chest.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
        player.getInventory().setItem(9, new ItemStack(Items.APPLE, 3));
        // Dirt first; nonsense indexes are ignored; the sword is missing and follows at the end.
        perform(player, InventoryAction.SORT, false, false, List.of(-5, 5, 9000, 2));
        expect(chest.getItem(0), Items.DIRT, 10, "slot 0");
        expect(chest.getItem(1), Items.STONE, 64, "slot 1");
        expect(chest.getItem(2), Items.STONE, 16, "slot 2");
        expect(chest.getItem(3), Items.DIAMOND_SWORD, 1, "slot 3");
        check(chest.getItem(4).isEmpty() && chest.getItem(20).isEmpty(), "gaps after sorting");
        check(player.containerMenu.getCarried().isEmpty(), "item left on the cursor");
        expect(player.getInventory().getItem(9), Items.APPLE, 3, "the untouched inventory");
        helper.succeed();
    }

    @GameTest
    public void bundlesAreMovedAndNotFilled(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = openChest(player);
        chest.setItem(0, new ItemStack(Items.STONE, 5));
        chest.setItem(1, new ItemStack(Items.BUNDLE));
        chest.setItem(2, new ItemStack(Items.DIRT, 5));
        perform(player, InventoryAction.SORT, false, false, List.of(1, 2, 0));
        expect(chest.getItem(0), Items.BUNDLE, 1, "slot 0");
        check(chest.getItem(0).get(DataComponents.BUNDLE_CONTENTS).isEmpty(), "items went into the bundle");
        expect(chest.getItem(1), Items.DIRT, 5, "slot 1");
        expect(chest.getItem(2), Items.STONE, 5, "slot 2");
        helper.succeed();
    }

    @GameTest
    public void hotbarAndArmorStayUnlessWanted(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().setItem(4, new ItemStack(Items.STONE, 7));
        player.getInventory().setItem(30, new ItemStack(Items.STONE, 5));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.STONE, 2));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        perform(player, InventoryAction.SORT, true, false, List.of());
        expect(player.getInventory().getItem(9), Items.STONE, 5, "first inventory slot");
        expect(player.getInventory().getItem(4), Items.STONE, 7, "hotbar");
        perform(player, InventoryAction.SORT, true, true, List.of());
        expect(player.getInventory().getItem(9), Items.STONE, 12, "first inventory slot with hotbar");
        check(player.getInventory().getItem(4).isEmpty(), "hotbar not sorted");
        expect(player.getOffhandItem(), Items.STONE, 2, "off-hand");
        check(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "armor moved");
        helper.succeed();
    }

    @GameTest
    public void transfersMatchingAndAll(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = openChest(player);
        chest.setItem(0, new ItemStack(Items.STONE, 60));
        player.getInventory().setItem(0, new ItemStack(Items.STONE, 1));
        player.getInventory().setItem(9, new ItemStack(Items.STONE, 10));
        player.getInventory().setItem(10, new ItemStack(Items.DIRT, 10));
        perform(player, InventoryAction.TRANSFER_MATCHING, true, false, List.of());
        expect(chest.getItem(0), Items.STONE, 64, "chest slot 0");
        expect(chest.getItem(1), Items.STONE, 6, "chest slot 1");
        expect(player.getInventory().getItem(10), Items.DIRT, 10, "item without a match");
        expect(player.getInventory().getItem(0), Items.STONE, 1, "hotbar");

        perform(player, InventoryAction.TRANSFER_ALL, true, false, List.of());
        expect(chest.getItem(2), Items.DIRT, 10, "chest slot 2");
        expect(player.getInventory().getItem(0), Items.STONE, 1, "hotbar");

        chest.setItem(5, new ItemStack(Items.DIAMOND, 3));
        perform(player, InventoryAction.TRANSFER_MATCHING, false, false, List.of());
        expect(chest.getItem(5), Items.DIAMOND, 3, "diamonds without a match");
        check(chest.getItem(0).isEmpty() && chest.getItem(1).isEmpty(), "stone was not taken");
        check(player.getInventory().countItem(Items.STONE) == 71, "stone lost or duplicated");

        perform(player, InventoryAction.TRANSFER_ALL, false, false, List.of());
        check(chest.isEmpty(), "chest not emptied");
        check(player.getInventory().countItem(Items.DIAMOND) == 3, "diamonds lost");
        expect(player.getInventory().getItem(0), Items.STONE, 1, "the hotbar although the inventory had room");
        for (int i = 1; i < 9; i++) {
            check(player.getInventory().getItem(i).isEmpty(), "something moved into the hotbar");
        }
        helper.succeed();
    }

    @GameTest
    public void takingUsesTheHotbarOnlyWhenTheInventoryIsFull(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = openChest(player);
        for (int i = 9; i < 35; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        player.getInventory().setItem(35, new ItemStack(Items.STONE, 60));
        chest.setItem(0, new ItemStack(Items.STONE, 20));
        chest.setItem(1, new ItemStack(Items.DIAMOND, 3));
        perform(player, InventoryAction.TRANSFER_ALL, false, false, List.of());
        check(chest.isEmpty(), "chest not emptied");
        expect(player.getInventory().getItem(35), Items.STONE, 64, "the last free place of the inventory");
        int stone = 0;
        int diamonds = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            stone += stack.is(Items.STONE) ? stack.getCount() : 0;
            diamonds += stack.is(Items.DIAMOND) ? stack.getCount() : 0;
        }
        check(stone == 16 && diamonds == 3, "hotbar holds " + stone + " stone and " + diamonds + " diamonds");

        // Everything full: the rest stays in the chest, nothing on the cursor.
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
        }
        chest.setItem(4, new ItemStack(Items.APPLE, 5));
        perform(player, InventoryAction.TRANSFER_ALL, false, false, List.of());
        expect(chest.getItem(4), Items.APPLE, 5, "chest slot 4");
        check(player.containerMenu.getCarried().isEmpty(), "item left on the cursor");
        helper.succeed();
    }

    @GameTest
    public void badRequestsChangeNothing(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = openChest(player);
        chest.setItem(3, new ItemStack(Items.STONE, 5));
        int id = player.containerMenu.containerId;
        InventoryActions.perform(player, new InventoryActionPayload(id + 1, InventoryAction.SORT, false, false, List.of()));
        InventoryActions.perform(player, new InventoryActionPayload(id, 99, false, false, List.of()));
        InventoryActions.perform(player, new InventoryActionPayload(id, -1, false, false, List.of()));
        player.containerMenu.setCarried(new ItemStack(Items.DIRT));
        perform(player, InventoryAction.SORT, false, false, List.of());
        expect(chest.getItem(3), Items.STONE, 5, "chest slot 3");
        expect(player.containerMenu.getCarried(), Items.DIRT, 1, "cursor");
        helper.succeed();
    }

    @GameTest
    public void craftingGridIsNoStorage(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CraftingMenu(id, inventory), Component.literal("crafting")));
        check(player.containerMenu instanceof CraftingMenu, "crafting table did not open");
        check(!MenuSlots.hasStorage(player.containerMenu, player), "crafting grid counts as storage");
        check(!MenuSlots.hasStorage(player.inventoryMenu, player), "own inventory counts as storage");
        check(MenuSlots.player(player.inventoryMenu, player, true).size() == 36, "wrong number of inventory slots");
        helper.succeed();
    }

    /** A full double chest: worst case for the time of one request. */
    @GameTest
    public void fullDoubleChestIsSortedCompletely(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        SimpleContainer chest = new SimpleContainer(54);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory, chest),
                Component.translatable("container.chestDouble")));
        List<Item> items = List.of(Items.STONE, Items.DIRT, Items.APPLE, Items.DIAMOND, Items.EGG, Items.IRON_SWORD, Items.OAK_LOG);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 54; i++) {
            order.add(i);
        }
        int total = 0;
        long[] micros = new long[50];
        for (int round = 0; round < micros.length; round++) {
            total = 0;
            for (int i = 0; i < 54; i++) {
                ItemStack stack = new ItemStack(items.get(i * 5 % items.size()));
                stack.setCount(1 + i * 7 % stack.getMaxStackSize());
                total += stack.getCount();
                chest.setItem(i, stack);
            }
            long start = System.nanoTime();
            perform(player, InventoryAction.SORT, false, false, order);
            micros[round] = (System.nanoTime() - start) / 1000;
        }
        long first = micros[0];
        Arrays.sort(micros);
        LoggerFactory.getLogger("true_essentials/gametest").info(
                "[benchmark] sorting a full double chest: first {} us, median of {} rounds {} us", first, micros.length, micros[micros.length / 2]);
        int after = 0;
        List<Item> seen = new ArrayList<>();
        for (int i = 0; i < 54; i++) {
            ItemStack stack = chest.getItem(i);
            after += stack.getCount();
            if (!stack.isEmpty() && (seen.isEmpty() || seen.getLast() != stack.getItem())) {
                check(!seen.contains(stack.getItem()), stack + " is split into two groups");
                seen.add(stack.getItem());
            }
        }
        check(after == total, "items lost or duplicated: " + total + " -> " + after);
        check(seen.size() == items.size(), "kinds missing");
        check(player.containerMenu.getCarried().isEmpty(), "item left on the cursor");
        helper.succeed();
    }

    /** Package E6: the game test server runs with the default config, 16 potions or stews per slot. */
    @GameTest
    public void potionsAndStewsStack(GameTestHelper helper) {
        for (Item item : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION, Items.MUSHROOM_STEW, Items.RABBIT_STEW,
                Items.BEETROOT_SOUP, Items.SUSPICIOUS_STEW)) {
            check(new ItemStack(item).getMaxStackSize() == 16, item + " stacks to " + new ItemStack(item).getMaxStackSize());
        }
        check(new ItemStack(Items.DIAMOND_SWORD).getMaxStackSize() == 1, "other items changed too");
        ItemStack custom = new ItemStack(Items.POTION);
        custom.set(DataComponents.MAX_STACK_SIZE, 4);
        check(custom.getMaxStackSize() == 4, "a stack size set on the stack was not kept");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(Items.POTION, 20));
        expect(player.getInventory().getItem(0), Items.POTION, 16, "first slot");
        expect(player.getInventory().getItem(1), Items.POTION, 4, "second slot");

        // Eating one stew of three: two stay in the hand, the bowl goes into the inventory.
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSHROOM_STEW, 3));
        ItemStack left = player.getMainHandItem().finishUsingItem(helper.getLevel(), player);
        expect(left, Items.MUSHROOM_STEW, 2, "the hand after eating");
        check(player.getInventory().contains(new ItemStack(Items.BOWL)), "no bowl after eating");

        // A thrown splash potion starts the cooldown.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPLASH_POTION, 5));
        Items.SPLASH_POTION.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        expect(player.getMainHandItem(), Items.SPLASH_POTION, 4, "the hand after throwing");
        check(player.getCooldowns().isOnCooldown(new ItemStack(Items.SPLASH_POTION)), "no cooldown after throwing");

        // Hoppers still put only one potion into a brewing stand slot.
        BrewingStandBlockEntity stand = new BrewingStandBlockEntity(BlockPos.ZERO, Blocks.BREWING_STAND.defaultBlockState());
        check(stand.getMaxStackSize(new ItemStack(Items.POTION)) == 1, "the brewing stand takes stacks of potions");
        check(stand.getMaxStackSize(new ItemStack(Items.BLAZE_POWDER)) == 64, "the brewing stand fuel is limited");
        helper.succeed();
    }
}
