package net.mavenmc.backpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.backpacks.BackpackContainer;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackTier;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Server game tests for True Backpacks B1: registration, contents in the item, no nesting, locked open backpack. */
public final class TrueBackpacksGameTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @GameTest
    public void allTiersAreRegistered(GameTestHelper helper) {
        for (BackpackTier tier : BackpackTier.values()) {
            BackpackItem item = BackpackItems.get(tier);
            check(item != null, tier + " missing");
            check(BuiltInRegistries.ITEM.getKey(item).equals(TrueBackpacks.id(tier.itemId())), tier + " has a wrong id");
            ItemStack stack = new ItemStack(item);
            check(stack.getMaxStackSize() == 1, tier + " must not stack");
            check(!item.canFitInsideContainerItems(), tier + " must not fit into shulker boxes or bundles");
        }
        helper.succeed();
    }

    @GameTest
    public void contentsLiveInTheItem(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.BAMBOO));
        BackpackContainer container = new BackpackContainer(backpack, BackpackTier.BAMBOO.slots());
        container.setItem(26, new ItemStack(Items.DIAMOND, 12));
        ItemStack copy = backpack.copy();
        BackpackContainer reopened = new BackpackContainer(copy, BackpackTier.BAMBOO.slots());
        check(reopened.getItem(26).is(Items.DIAMOND) && reopened.getItem(26).getCount() == 12,
                "contents were not stored in the item");
        helper.succeed();
    }

    @GameTest
    public void noBackpackInsideABackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        BackpackContainer container = new BackpackContainer(backpack, BackpackTier.LEATHER.slots());
        check(!container.canPlaceItem(0, new ItemStack(BackpackItems.get(BackpackTier.DIAMOND))), "backpack accepted");
        check(container.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX)), "shulker box refused");
        check(container.canPlaceItem(0, new ItemStack(Items.FEATHER)), "feather refused");
        helper.succeed();
    }

    @GameTest
    public void openBackpackIsLockedAndRefusesBackpacks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        player.getInventory().setItem(9, new ItemStack(BackpackItems.get(BackpackTier.DIAMOND)));
        player.getInventory().setItem(10, new ItemStack(Items.FEATHER, 5));
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        check(player.containerMenu instanceof BackpackMenu, "backpack screen did not open");
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        int backpackSlots = BackpackTier.LEATHER.slots();
        // Menu slots: backpack (0..17), inventory rows 9..35 (18..44), hotbar 0..8 (45..53).
        int inventoryStart = backpackSlots;
        int hotbarStart = backpackSlots + 27;
        int selected = player.getInventory().getSelectedSlot();

        // Shift-click the feathers into the backpack: allowed.
        menu.clicked(inventoryStart + 1, 0, ContainerInput.QUICK_MOVE, player);
        check(menu.getSlot(0).getItem().is(Items.FEATHER), "feathers did not move into the backpack");
        // Shift-click the other backpack: refused, it stays in the inventory.
        menu.clicked(inventoryStart, 0, ContainerInput.QUICK_MOVE, player);
        check(player.getInventory().getItem(9).getItem() instanceof BackpackItem, "a backpack moved into the backpack");
        // The open backpack can't be picked up or swapped away.
        menu.clicked(hotbarStart + selected, 0, ContainerInput.PICKUP, player);
        check(player.getMainHandItem() == backpack, "the open backpack was picked up");
        menu.clicked(1, selected, ContainerInput.SWAP, player);
        check(player.getMainHandItem() == backpack, "the open backpack was swapped away");
        check(menu.stillValid(player), "menu closed although the backpack is still in the hand");

        // The contents are in the item right away.
        ItemStack reopened = backpack.copy();
        check(new BackpackContainer(reopened, backpackSlots).getItem(0).getCount() == 5, "contents not written to the item");
        helper.succeed();
    }

    @GameTest
    public void sneakRightClickPutsTheBackpackOn(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        check(BackSlot.inventory(player) != null, "players have no Trinkets back slot");
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.TURTLE_SHELL));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        player.setShiftKeyDown(true);
        backpack.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(BackSlot.worn(player) == backpack, "the backpack is not on the back");
        check(player.getMainHandItem().isEmpty(), "the backpack is still in the hand");

        // A second backpack swaps with the worn one.
        ItemStack second = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, second);
        second.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(BackSlot.worn(player) == second && player.getMainHandItem() == backpack, "backpacks did not swap");

        // Key B opens the worn one.
        player.setShiftKeyDown(false);
        check(BackpackItem.openWorn(player), "worn backpack did not open");
        check(player.containerMenu instanceof BackpackMenu menu && menu.getRowCount() == BackpackTier.LEATHER.rows(),
                "wrong screen for the worn backpack");
        helper.succeed();
    }
}
