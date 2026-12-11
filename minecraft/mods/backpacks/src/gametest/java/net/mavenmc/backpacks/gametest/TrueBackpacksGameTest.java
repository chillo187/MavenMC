package net.mavenmc.backpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.backpacks.BackpackContainer;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.BackpackMagnet;
import net.mavenmc.backpacks.BackpackModule;
import net.mavenmc.backpacks.BackpackBlock;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackBlockEntity;
import net.mavenmc.backpacks.BackpackPickup;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.BackpackRefill;
import net.mavenmc.backpacks.BeltSlot;
import net.mavenmc.backpacks.ModuleItem;
import net.mavenmc.backpacks.Quiver;
import net.mavenmc.backpacks.ToolBelt;
import net.mavenmc.backpacks.ModuleMenu;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Server game tests for True Backpacks B1: registration, contents in the item, no nesting, locked open backpack. */
public final class TrueBackpacksGameTest {
    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @GameTest
    public void allDesignsAreRegistered(GameTestHelper helper) {
        for (BackpackDesign design : BackpackDesign.values()) {
            BackpackItem item = BackpackItems.get(design);
            check(item != null, design + " missing");
            check(BuiltInRegistries.ITEM.getKey(item).equals(TrueBackpacks.id(design.itemId())), design + " has a wrong id");
            ItemStack stack = new ItemStack(item);
            check(stack.getMaxStackSize() == 1, design + " must not stack");
            check(!item.canFitInsideContainerItems(), design + " must not fit into shulker boxes or bundles");
            check(BackpackSlots.unlocked(stack) == BackpackSlots.START, design + " must start with one unlocked row");
            check(stack.has(net.minecraft.core.component.DataComponents.DAMAGE_RESISTANT), design + " must survive fire");
        }
        helper.succeed();
    }

    @GameTest
    public void contentsLiveInTheItem(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.BAMBOO));
        BackpackContainer container = new BackpackContainer(backpack);
        container.setItem(26, new ItemStack(Items.DIAMOND, 12));
        ItemStack copy = backpack.copy();
        BackpackContainer reopened = new BackpackContainer(copy);
        check(reopened.getItem(26).is(Items.DIAMOND) && reopened.getItem(26).getCount() == 12,
                "contents were not stored in the item");
        helper.succeed();
    }

    @GameTest
    public void noBackpackInsideABackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackContainer container = new BackpackContainer(backpack);
        check(!container.canPlaceItem(0, new ItemStack(BackpackItems.get(BackpackDesign.DIAMOND))), "backpack accepted");
        check(container.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX)), "shulker box refused");
        check(container.canPlaceItem(0, new ItemStack(Items.FEATHER)), "feather refused");
        helper.succeed();
    }

    @GameTest
    public void openBackpackIsLockedAndRefusesBackpacks(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        player.getInventory().setItem(9, new ItemStack(BackpackItems.get(BackpackDesign.DIAMOND)));
        player.getInventory().setItem(10, new ItemStack(Items.FEATHER, 5));
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        check(player.containerMenu instanceof BackpackMenu, "backpack screen did not open");
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        int backpackSlots = BackpackSlots.MAX;
        // Menu slots: backpack (0..53), inventory rows 9..35 (54..80), hotbar 0..8 (81..89).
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
        check(new BackpackContainer(reopened).getItem(0).getCount() == 5, "contents not written to the item");
        helper.succeed();
    }

    @GameTest
    public void sneakRightClickPutsTheBackpackOn(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        check(BackSlot.inventory(player) != null, "players have no Trinkets back slot");
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.TURTLE_SHELL));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        player.setShiftKeyDown(true);
        backpack.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(BackSlot.worn(player) == backpack, "the backpack is not on the back");
        check(player.getMainHandItem().isEmpty(), "the backpack is still in the hand");

        // A second backpack swaps with the worn one.
        ItemStack second = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, second);
        second.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        check(BackSlot.worn(player) == second && player.getMainHandItem() == backpack, "backpacks did not swap");

        // Key B opens the worn one.
        player.setShiftKeyDown(false);
        check(BackpackItem.openWorn(player), "worn backpack did not open");
        check(player.containerMenu instanceof BackpackMenu menu && menu.getRowCount() == BackpackSlots.ROWS,
                "wrong screen for the worn backpack");
        helper.succeed();
    }

    private static ItemStack filledBackpack(BackpackDesign design) {
        ItemStack backpack = new ItemStack(BackpackItems.get(design));
        BackpackContainer container = new BackpackContainer(backpack);
        container.setItem(3, new ItemStack(Items.FEATHER, 7));
        return backpack;
    }

    private static BackpackBlockEntity placed(GameTestHelper helper, BlockPos relative, ItemStack stack) {
        BlockPos pos = helper.absolutePos(relative);
        check(BackpackItem.place(helper.getLevel(), pos, Direction.NORTH, stack), "backpack could not be placed");
        check(helper.getLevel().getBlockEntity(pos) instanceof BackpackBlockEntity, "no block entity");
        return (BackpackBlockEntity) helper.getLevel().getBlockEntity(pos);
    }

    @GameTest
    public void placedBackpackKeepsItsContents(GameTestHelper helper) {
        BackpackBlockEntity backpack = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.NETHERITE));
        check(backpack.getContainerSize() == BackpackSlots.MAX, "wrong size");
        check(backpack.getItem(3).is(Items.FEATHER) && backpack.getItem(3).getCount() == 7, "contents lost when placing");
        check(!backpack.canPlaceItem(0, new ItemStack(BackpackItems.get(BackpackDesign.LEATHER))), "hopper could insert a backpack");
        check(helper.getBlockState(new BlockPos(1, 1, 1)).getValue(BackpackBlock.FACING) == Direction.NORTH, "wrong facing");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BackpackBlock.open(player, backpack);
        check(player.containerMenu instanceof BackpackMenu menu && menu.getRowCount() == BackpackSlots.ROWS,
                "placed backpack did not open");
        helper.succeed();
    }

    @GameTest
    public void miningPutsTheBackpackIntoTheInventory(GameTestHelper helper) {
        placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.BAMBOO));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 1, 1)));
        helper.assertBlockNotPresent(BackpackBlocks.get(BackpackDesign.BAMBOO), new BlockPos(1, 1, 1));
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(BackpackItems.get(BackpackDesign.BAMBOO)));
        boolean found = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(BackpackItems.get(BackpackDesign.BAMBOO))) {
                found = new BackpackContainer(stack).getItem(3).getCount() == 7;
            }
        }
        check(found, "mined backpack (with contents) is not in the inventory, slot " + slot);
        helper.succeed();
    }

    @GameTest
    public void sneakPickUpPutsTheBackpackIntoTheHand(GameTestHelper helper) {
        BackpackBlockEntity backpack = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.TURTLE_SHELL));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        BackpackBlock.pickUp(player, backpack);
        helper.assertBlockNotPresent(BackpackBlocks.get(BackpackDesign.TURTLE_SHELL), new BlockPos(1, 1, 1));
        ItemStack held = player.getMainHandItem();
        check(held.is(BackpackItems.get(BackpackDesign.TURTLE_SHELL)), "backpack is not in the hand");
        check(new BackpackContainer(held).getItem(3).getCount() == 7, "contents lost");
        helper.succeed();
    }

    @GameTest
    public void removedBackpackDropsWithContents(GameTestHelper helper) {
        placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.LEATHER));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().removeBlock(pos, false);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2));
        check(drops.size() == 1 && drops.getFirst().getItem().is(BackpackItems.get(BackpackDesign.LEATHER)),
                "expected exactly one dropped backpack, got " + drops.size());
        check(new BackpackContainer(drops.getFirst().getItem()).getItem(3).getCount() == 7,
                "dropped backpack lost its contents");
        helper.succeed();
    }

    private static ServerPlayer wearing(GameTestHelper helper, ItemStack backpack) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BackSlot.inventory(player).setItem(0, backpack);
        return player;
    }

    @GameTest
    public void pickedUpItemsGoIntoTheWornBackpackFirst(GameTestHelper helper) {
        ServerPlayer player = wearing(helper, filledBackpack(BackpackDesign.LEATHER));
        ItemEntity feathers = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.FEATHER, 3));
        helper.getLevel().addFreshEntity(feathers);
        feathers.playerTouch(player);
        ItemStack worn = BackSlot.worn(player);
        check(new BackpackContainer(worn).getItem(3).getCount() == 10,
                "feathers did not go into the backpack stack");
        check(feathers.isRemoved(), "item entity still there");
        check(player.getInventory().findSlotMatchingItem(new ItemStack(Items.FEATHER)) == -1, "feathers went into the inventory");
        helper.succeed();
    }

    @GameTest
    public void fullInventoryUsesFreeBackpackSlots(GameTestHelper helper) {
        ServerPlayer player = wearing(helper, new ItemStack(BackpackItems.get(BackpackDesign.BAMBOO)));
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }
        ItemEntity diamonds = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.DIAMOND, 2));
        helper.getLevel().addFreshEntity(diamonds);
        diamonds.playerTouch(player);
        ItemStack slot0 = new BackpackContainer(BackSlot.worn(player)).getItem(0);
        check(slot0.is(Items.DIAMOND) && slot0.getCount() == 2, "diamonds did not go into a free backpack slot");
        helper.succeed();
    }

    @GameTest
    public void lockedSlotsAreUnlockedForLevels(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.giveExperienceLevels(3);
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        check(menu.unlocked() == 9, "a new backpack must have 9 unlocked slots");
        check(!menu.getSlot(9).mayPlace(new ItemStack(Items.FEATHER)), "locked slot accepted an item");
        check(menu.getSlot(8).mayPlace(new ItemStack(Items.FEATHER)), "unlocked slot refused an item");
        check(menu.clickMenuButton(player, BackpackMenu.UNLOCK_NEXT), "unlock with enough levels failed");
        check(player.experienceLevel == 2, "unlocking slot 10 must cost 1 level, levels left " + player.experienceLevel);
        check(BackpackSlots.unlocked(backpack) == 10 && menu.unlocked() == 10, "unlock not stored in the backpack");
        check(menu.getSlot(9).mayPlace(new ItemStack(Items.FEATHER)), "unlocked slot still refuses items");
        player.setExperienceLevels(0);
        check(!menu.clickMenuButton(player, BackpackMenu.UNLOCK_NEXT), "unlock without levels succeeded");
        check(BackpackSlots.unlocked(backpack) == 10, "unlock without levels changed the backpack");
        helper.succeed();
    }

    @GameTest
    public void placedBackpackKeepsItsUnlocks(GameTestHelper helper) {
        ItemStack stack = filledBackpack(BackpackDesign.DIAMOND);
        stack.set(BackpackSlots.Components.UNLOCKED, 20);
        BackpackBlockEntity backpack = placed(helper, new BlockPos(1, 1, 1), stack);
        check(backpack.unlocked() == 20, "placed backpack lost its unlocks");
        check(!backpack.canPlaceItem(25, new ItemStack(Items.FEATHER)), "hopper could fill a locked slot");
        check(backpack.canPlaceItem(19, new ItemStack(Items.FEATHER)), "hopper could not fill an unlocked slot");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.giveExperienceLevels(5);
        BackpackBlock.open(player, backpack);
        check(((BackpackMenu) player.containerMenu).clickMenuButton(player, BackpackMenu.UNLOCK_NEXT), "unlock failed");
        check(player.experienceLevel == 3, "slot 21 must cost 2 levels");
        check(BackpackSlots.unlocked(backpack.takeAsItem()) == 21, "unlock of the placed backpack not kept");
        helper.succeed();
    }

    @GameTest
    public void sortMergesAndOrdersOnlyUnlockedSlots(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackContainer fill = new BackpackContainer(backpack);
        fill.setItem(1, new ItemStack(Items.STONE, 40));
        fill.setItem(4, new ItemStack(Items.APPLE, 3));
        fill.setItem(7, new ItemStack(Items.STONE, 40));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        check(menu.clickMenuButton(player, BackpackMenu.SORT), "sort failed");
        BackpackContainer sorted = new BackpackContainer(backpack);
        check(sorted.getItem(0).is(Items.APPLE) && sorted.getItem(0).getCount() == 3, "apples not first: " + sorted.getItem(0));
        check(sorted.getItem(1).is(Items.STONE) && sorted.getItem(1).getCount() == 64, "stone not merged: " + sorted.getItem(1));
        check(sorted.getItem(2).is(Items.STONE) && sorted.getItem(2).getCount() == 16, "stone rest missing: " + sorted.getItem(2));
        check(sorted.getItem(3).isEmpty() && sorted.getItem(7).isEmpty(), "old slots not cleared");
        helper.succeed();
    }

    @GameTest
    public void renameSetsAndClearsTheName(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.BAMBOO));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        menu.rename("  Abenteuer  ");
        check(backpack.getHoverName().getString().equals("Abenteuer"), "name not set: " + backpack.getHoverName().getString());
        menu.rename("x".repeat(80));
        check(backpack.getHoverName().getString().length() == BackpackMenu.MAX_NAME_LENGTH, "name not shortened");
        menu.rename("   ");
        check(!backpack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME), "blank name did not clear the name");

        BackpackBlockEntity placed = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.LEATHER));
        BackpackBlock.open(player, placed);
        ((BackpackMenu) player.containerMenu).rename("Lager");
        check(placed.takeAsItem().getHoverName().getString().equals("Lager"), "placed backpack lost its name");
        helper.succeed();
    }

    @GameTest
    public void pickupNeverFillsLockedSlots(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackContainer fill = new BackpackContainer(backpack);
        for (int i = 0; i < BackpackSlots.START; i++) {
            fill.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        ServerPlayer player = wearing(helper, backpack);
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }
        ItemStack diamonds = new ItemStack(Items.DIAMOND, 2);
        BackpackPickup.insert(player, diamonds);
        check(diamonds.getCount() == 2, "diamonds went into a locked backpack slot");
        check(new BackpackContainer(BackSlot.worn(player)).getItem(9).isEmpty(), "locked slot was filled");
        helper.succeed();
    }

    /**
     * Helpers for the B6 tests (survival player wearing a backpack).
     */
    private static ServerPlayer survivalWearing(GameTestHelper helper, ItemStack backpack) {
        ServerPlayer player = wearing(helper, backpack);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest
    public void bowNoLongerUsesArrowsFromTheBackpackItself(GameTestHelper helper) {
        // Modules rework (spec section 13): ammunition comes from the Quiver module, not from the backpack contents.
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        new BackpackContainer(backpack).setItem(5, new ItemStack(Items.ARROW, 5));
        BackpackModule.setBays(backpack, BackpackModule.unlock(0, BackpackModule.QUIVER));
        ServerPlayer player = survivalWearing(helper, backpack);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        check(player.getProjectile(bow).isEmpty(), "the bow must not take arrows from the backpack contents");
        helper.succeed();
    }

    private static ItemStack quiverWith(ItemStack... stacks) {
        ItemStack quiver = new ItemStack(Quiver.item());
        NonNullList<ItemStack> items = NonNullList.withSize(Quiver.SIZE, ItemStack.EMPTY);
        for (int i = 0; i < stacks.length; i++) {
            items.set(i, stacks[i]);
        }
        Quiver.store(quiver, items);
        return quiver;
    }

    @GameTest
    public void wornQuiverGivesSelectedArrowsAfterHandsBeforeInventory(GameTestHelper helper) {
        // Spec section 13: off hand, then the selected quiver slot, then the other quiver slots, then the inventory.
        ItemStack quiver = quiverWith(new ItemStack(Items.ARROW, 5), ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 3));
        ServerPlayer player = survivalWearing(helper, quiver);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.getInventory().add(new ItemStack(Items.TIPPED_ARROW, 10));
        check(player.getProjectile(bow).is(Items.ARROW), "slot 0 is selected, so plain arrows must come first");
        check(Quiver.select(player, 2), "selecting a quiver slot failed");
        ItemStack ammo = player.getProjectile(bow);
        check(ammo.is(Items.SPECTRAL_ARROW), "the selected spectral arrows must come first, got " + ammo);
        ammo.shrink(1);
        Quiver.afterAmmoUse(player, ammo);
        check(Quiver.contents(BackSlot.worn(player)).get(2).getCount() == 2, "the shot arrow did not leave the quiver");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ARROW, 1));
        check(player.getProjectile(bow) == player.getOffhandItem(), "arrows in the off hand must come before the quiver");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        Quiver.store(BackSlot.worn(player), NonNullList.withSize(Quiver.SIZE, ItemStack.EMPTY));
        check(player.getProjectile(bow).is(Items.TIPPED_ARROW), "an empty quiver must fall back to the inventory");
        helper.succeed();
    }

    @GameTest
    public void quiverInstalledInTheBackpackShoots(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackModule.setBays(backpack, BackpackModule.unlock(0, BackpackModule.QUIVER));
        BackpackModule.install(backpack, BackpackModule.QUIVER, quiverWith(new ItemStack(Items.ARROW, 4)));
        ServerPlayer player = survivalWearing(helper, backpack);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        ItemStack ammo = player.getProjectile(bow);
        check(ammo.is(Items.ARROW), "the quiver in the bay must give arrows");
        ammo.shrink(1);
        Quiver.afterAmmoUse(player, ammo);
        ItemStack installed = BackpackModule.installed(BackSlot.worn(player), BackpackModule.QUIVER);
        check(Quiver.contents(installed).get(0).getCount() == 3, "the shot arrow did not leave the installed quiver");
        helper.succeed();
    }

    @GameTest
    public void quiverTakesOnlyArrowsAndOpensFromTheBay(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Quiver.item()));
        Quiver.item().use(player.level(), player, InteractionHand.MAIN_HAND);
        check(player.containerMenu instanceof ModuleMenu, "right-click did not open the quiver");
        ModuleMenu menu = (ModuleMenu) player.containerMenu;
        check(!menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)), "stone fits into the quiver");
        check(menu.getSlot(0).mayPlace(new ItemStack(Items.SPECTRAL_ARROW)), "spectral arrows do not fit into the quiver");
        menu.getSlot(4).set(new ItemStack(Items.ARROW, 7));
        check(Quiver.contents(player.getMainHandItem()).get(4).getCount() == 7, "quiver contents not saved in the item");
        player.closeContainer();

        // An installed quiver opens with the open button beside its bay; changes land in the backpack; back returns.
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackModule.setBays(backpack, BackpackModule.unlock(0, BackpackModule.QUIVER));
        BackpackModule.install(backpack, BackpackModule.QUIVER, quiverWith());
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu backpackMenu = (BackpackMenu) player.containerMenu;
        check(backpackMenu.clickMenuButton(player, BackpackMenu.OPEN_MODULE + BackpackModule.QUIVER.bay()), "open button did not open the quiver");
        check(player.containerMenu instanceof ModuleMenu, "the installed quiver did not open");
        player.containerMenu.getSlot(0).set(new ItemStack(Items.ARROW, 9));
        ItemStack installed = BackpackModule.installed(player.getMainHandItem(), BackpackModule.QUIVER);
        check(Quiver.contents(installed).get(0).getCount() == 9, "arrows put into the installed quiver were lost");
        check(((ModuleMenu) player.containerMenu).fromBackpack(), "the back arrow is missing");
        check(player.containerMenu.clickMenuButton(player, ModuleMenu.BACK), "back failed");
        check(player.containerMenu instanceof BackpackMenu, "back did not reopen the backpack");

        // Like a bundle: arrows on the cursor clicked onto the installed quiver go in.
        BackpackMenu reopened = (BackpackMenu) player.containerMenu;
        reopened.setCarried(new ItemStack(Items.SPECTRAL_ARROW, 10));
        reopened.clicked(reopened.moduleSlot(BackpackModule.QUIVER).index, 0, ContainerInput.PICKUP, player);
        check(reopened.getCarried().isEmpty(), "the arrows stayed on the cursor");
        installed = BackpackModule.installed(player.getMainHandItem(), BackpackModule.QUIVER);
        check(Quiver.count(installed) == 19, "arrows clicked onto the installed quiver were lost: " + Quiver.count(installed));
        helper.succeed();
    }

    @GameTest
    public void toolBeltSwapsToolsWornOrInstalled(GameTestHelper helper) {
        check(ToolBelt.mayHold(new ItemStack(Items.IRON_PICKAXE)) && ToolBelt.mayHold(new ItemStack(Items.SHEARS)), "tools refused");
        check(!ToolBelt.mayHold(new ItemStack(Items.STONE)), "stackable items fit into the tool belt");
        check(!ToolBelt.mayHold(new ItemStack(Items.SHULKER_BOX)) && !ToolBelt.mayHold(new ItemStack(Quiver.item())),
                "containers fit into the tool belt");

        // Worn in the belt slot (sneak + right-click).
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        ItemStack belt = new ItemStack(ToolBelt.item());
        ModuleItem.insert(belt, new ItemStack(Items.IRON_PICKAXE));
        player.setItemInHand(InteractionHand.MAIN_HAND, belt);
        check(BeltSlot.equipFromHand(player, InteractionHand.MAIN_HAND), "the tool belt did not go into the belt slot");
        check(BeltSlot.worn(player).getItem() == ToolBelt.item() && player.getMainHandItem().isEmpty(), "belt not worn");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        check(ToolBelt.swap(player, 0), "swap failed");
        check(player.getMainHandItem().is(Items.IRON_PICKAXE), "the pickaxe did not come into the hand");
        check(ModuleItem.contents(BeltSlot.worn(player)).get(0).is(Items.IRON_SWORD), "the sword did not go into the belt");
        check(ToolBelt.swap(player, 1) && player.getMainHandItem().isEmpty(), "an empty belt slot did not take the tool");
        check(ModuleItem.contents(BeltSlot.worn(player)).get(1).is(Items.IRON_PICKAXE), "the pickaxe is not in slot 2");
        // A held item that is no tool goes into the inventory instead.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE, 12));
        check(ToolBelt.swap(player, 0) && player.getMainHandItem().is(Items.IRON_SWORD), "no swap with a non-tool in hand");
        check(player.getInventory().contains(new ItemStack(Items.STONE)), "the stone was lost");
        ItemStack sword = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(!ToolBelt.swap(player, 5), "swapping nothing with an empty slot changed something");
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);

        // Installed in the backpack's tool belt bay (no belt worn).
        BeltSlot.inventory(player).setItem(0, ItemStack.EMPTY);
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackModule.setBays(backpack, BackpackModule.unlock(0, BackpackModule.TOOL_BELT));
        ItemStack installedBelt = new ItemStack(ToolBelt.item());
        ModuleItem.insert(installedBelt, new ItemStack(Items.SHEARS));
        BackpackModule.install(backpack, BackpackModule.TOOL_BELT, installedBelt);
        BackSlot.inventory(player).setItem(0, backpack);
        check(ToolBelt.swap(player, 0) && player.getMainHandItem().is(Items.SHEARS), "the installed tool belt did not swap");
        check(ModuleItem.contents(BackpackModule.installed(BackSlot.worn(player), BackpackModule.TOOL_BELT)).get(0)
                .is(Items.IRON_SWORD), "the sword did not go into the installed tool belt");
        helper.succeed();
    }

    @GameTest
    public void pickedUpArrowsGoIntoTheQuiverIfItHoldsThatType(GameTestHelper helper) {
        // Owner 2026-12-11: arrows of a type already in the quiver go there, not into the backpack or the inventory.
        ServerPlayer player = survivalWearing(helper, quiverWith(new ItemStack(Items.ARROW, 10)));
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
        net.minecraft.world.entity.item.ItemEntity arrows = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
                player.getX(), player.getY(), player.getZ(), new ItemStack(Items.ARROW, 5));
        arrows.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(arrows);
        arrows.playerTouch(player);
        check(Quiver.count(BackSlot.worn(player)) == 15, "arrows not in the quiver: " + Quiver.count(BackSlot.worn(player)));
        check(!player.getInventory().contains(new ItemStack(Items.ARROW)), "arrows went into the inventory");
        net.minecraft.world.entity.item.ItemEntity spectral = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
                player.getX(), player.getY(), player.getZ(), new ItemStack(Items.SPECTRAL_ARROW, 3));
        spectral.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(spectral);
        spectral.playerTouch(player);
        check(player.getInventory().contains(new ItemStack(Items.SPECTRAL_ARROW)), "a new arrow type must go into the inventory");
        check(Quiver.count(BackSlot.worn(player)) == 15, "a new arrow type went into the quiver");
        // A shot arrow lying on the ground is picked up whole (AbstractArrowMixin uses this).
        check(Quiver.pickUpWhole(player, new ItemStack(Items.ARROW)), "a shot arrow did not go into the quiver");
        check(Quiver.count(BackSlot.worn(player)) == 16, "shot arrow count wrong: " + Quiver.count(BackSlot.worn(player)));
        helper.succeed();
    }

    @GameTest
    public void quiverFillsLikeABundle(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(9, new ItemStack(Items.ARROW, 40));
        player.getInventory().setItem(10, new ItemStack(Quiver.item()));
        var menu = player.inventoryMenu;
        int arrowsIndex = -1;
        int quiverIndex = -1;
        for (Slot slot : menu.slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() == 9) arrowsIndex = slot.index;
            if (slot.container == player.getInventory() && slot.getContainerSlot() == 10) quiverIndex = slot.index;
        }
        // Quiver on the cursor, clicked on the arrows: they go in.
        menu.clicked(quiverIndex, 0, ContainerInput.PICKUP, player);
        menu.clicked(arrowsIndex, 0, ContainerInput.PICKUP, player);
        check(player.getInventory().getItem(9).isEmpty(), "the arrows were not taken into the quiver");
        check(Quiver.count(menu.getCarried()) == 40, "quiver on the cursor holds " + Quiver.count(menu.getCarried()));
        // Right-click on an empty slot puts the last stack back out.
        menu.clicked(arrowsIndex, 1, ContainerInput.PICKUP, player);
        check(player.getInventory().getItem(9).getCount() == 40, "right-click did not take the arrows out");
        // Arrows on the cursor clicked on the quiver in a slot: they go in; stone does not.
        menu.clicked(quiverIndex, 0, ContainerInput.PICKUP, player);
        menu.clicked(arrowsIndex, 0, ContainerInput.PICKUP, player);
        menu.clicked(quiverIndex, 0, ContainerInput.PICKUP, player);
        check(menu.getCarried().isEmpty() && Quiver.count(player.getInventory().getItem(10)) == 40, "arrows not put into the quiver");
        helper.succeed();
    }

    @GameTest
    public void refillTakesOneStackFromTheWornBackpack(GameTestHelper helper) {
        // Request of True Essentials (auto refill, 2026-12-10): payload true_backpacks:refill_from_backpack.
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        BackpackContainer contents = new BackpackContainer(backpack);
        contents.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
        contents.setItem(2, new ItemStack(Items.COBBLESTONE, 20));
        ServerPlayer player = survivalWearing(helper, backpack);
        player.getInventory().setItem(3, new ItemStack(Items.DIRT));
        check(!BackpackRefill.refill(player, 3, new ItemStack(Items.COBBLESTONE)), "an occupied slot was refilled");
        check(!BackpackRefill.refill(player, 20, new ItemStack(Items.COBBLESTONE)), "a non-hand slot was refilled");
        check(!BackpackRefill.refill(player, 0, new ItemStack(Items.STONE)), "an item not in the backpack was refilled");
        check(BackpackRefill.refill(player, 0, new ItemStack(Items.COBBLESTONE)), "refill failed");
        check(player.getInventory().getItem(0).getCount() == 64, "not one full stack moved");
        check(new BackpackContainer(BackSlot.worn(player)).getItem(1).isEmpty(), "the stack stayed in the backpack");
        check(BackpackRefill.refill(player, 40, new ItemStack(Items.COBBLESTONE)), "off hand refill failed");
        check(player.getOffhandItem().getCount() == 20, "off hand got the wrong stack");
        helper.succeed();
    }

    @GameTest
    public void baysUnlockFor30LevelsAndTakeModules(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.giveExperienceLevels(29);
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        int unlockMagnet = BackpackMenu.UNLOCK_BAY + BackpackModule.MAGNET.bay();
        check(!menu.clickMenuButton(player, unlockMagnet), "bay unlocked with 29 levels");
        player.giveExperienceLevels(1);
        check(menu.clickMenuButton(player, unlockMagnet), "bay unlock with 30 levels failed");
        check(player.experienceLevel == 0, "a bay must cost 30 levels");
        check(menu.bayUnlocked(BackpackModule.MAGNET) && !menu.bayUnlocked(BackpackModule.QUIVER), "wrong bays unlocked");
        check(!BackpackModule.active(backpack, BackpackModule.MAGNET), "an unlocked but empty bay must do nothing");

        // Only module items fit (the magnet bay takes True Accessories' Universal Magnet, tag modules/magnet).
        check(!menu.moduleSlot(BackpackModule.MAGNET).mayPlace(new ItemStack(Items.COMPASS)), "a compass fits into the magnet bay");
        check(!menu.moduleSlot(BackpackModule.QUIVER).mayPlace(new ItemStack(Quiver.item())), "a quiver fits into a locked bay");

        // Modules go in and out by drag and drop; shift-click puts an installed module into the inventory.
        menu.moduleSlot(BackpackModule.MAGNET).set(new ItemStack(Items.COMPASS));
        check(BackpackModule.active(backpack, BackpackModule.MAGNET), "installed module not active");
        // The magnet's on/off button: off keeps it installed but inactive (owner 2026-12-11).
        check(menu.clickMenuButton(player, BackpackMenu.SWITCH_MODULE + BackpackModule.MAGNET.bay()), "switching off failed");
        check(!BackpackModule.active(backpack, BackpackModule.MAGNET) && !menu.moduleSwitchedOn(BackpackModule.MAGNET),
                "a switched-off magnet is still active");
        check(menu.bayUnlocked(BackpackModule.MAGNET), "switching off changed the unlocked bays");
        check(menu.clickMenuButton(player, BackpackMenu.SWITCH_MODULE + BackpackModule.MAGNET.bay()), "switching on failed");
        check(BackpackModule.active(backpack, BackpackModule.MAGNET), "the magnet did not come back on");
        check(!menu.clickMenuButton(player, BackpackMenu.SWITCH_MODULE + BackpackModule.QUIVER.bay()), "the quiver bay has a switch");
        menu.quickMoveStack(player, menu.moduleSlot(BackpackModule.MAGNET).index);
        check(player.getInventory().contains(new ItemStack(Items.COMPASS)), "module did not go into the inventory");
        check(!BackpackModule.active(backpack, BackpackModule.MAGNET), "bay still holds the module");
        check(BackpackModule.unlocked(BackpackModule.bays(backpack), BackpackModule.MAGNET), "taking out must keep the bay unlocked");
        check(menu.quickMoveStack(player, menu.moduleSlot(BackpackModule.QUIVER).index).isEmpty(), "empty bay gave something out");
        check(!menu.clickMenuButton(player, BackpackMenu.OPEN_MODULE + BackpackModule.MAGNET.bay()), "the magnet has no inventory to open");

        // Bays unlocked before the rework stored on/off bits above bit 2: they are ignored.
        ItemStack old = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        old.set(BackpackModule.Components.BAYS, 0b001001);
        check(BackpackModule.bays(old) == 0b001, "old on/off bits not ignored");
        helper.succeed();
    }

    @GameTest
    public void magnetModulePullsItemsIntoTheBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        ServerPlayer player = survivalWearing(helper, backpack);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
        net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
                player.getX() + 4, player.getY() + 0.5, player.getZ(), new ItemStack(Items.DIRT, 5));
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
        check(BackpackMagnet.pullItems(player) == 0, "magnet must do nothing while the bay is locked");
        ItemStack worn = BackSlot.worn(player);
        BackpackModule.setBays(worn, BackpackModule.unlock(0, BackpackModule.MAGNET));
        check(BackpackMagnet.pullItems(player) == 0, "magnet must do nothing without a module");
        // The Universal Magnet comes from True Accessories (not loaded in this test run); the bay logic only needs an
        // installed stack, so any item stands in for it here.
        BackpackModule.install(worn, BackpackModule.MAGNET, new ItemStack(Items.COMPASS));
        check(BackpackMagnet.pullItems(player) >= 1, "magnet did not pull the item");
        check(item.getDeltaMovement().x < 0, "item does not fly towards the player");
        ItemStack dirt = new ItemStack(Items.DIRT, 5);
        BackpackPickup.insert(player, dirt);
        check(dirt.isEmpty(), "with the magnet, collected items must go into the backpack first");
        check(new BackpackContainer(BackSlot.worn(player)).getItem(0).is(Items.DIRT), "dirt not in the backpack");
        // Owner bug 2026-12-11: with the backpack open, collected items must show in the open menu at once.
        check(BackpackItem.openWorn(player), "worn backpack did not open");
        ItemStack stone = new ItemStack(Items.COBBLESTONE, 5);
        BackpackPickup.insert(player, stone);
        check(player.containerMenu.getSlot(1).getItem().is(Items.COBBLESTONE), "the open backpack menu did not show the item");
        helper.succeed();
    }

    /** 26.3 has no EntityType constants: the panda type is looked up by id. */
    @SuppressWarnings("unchecked")
    private static net.minecraft.world.entity.animal.panda.Panda spawnPanda(GameTestHelper helper, BlockPos pos) {
        var type = (net.minecraft.world.entity.EntityType<net.minecraft.world.entity.animal.panda.Panda>)
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                        .getValue(net.minecraft.resources.Identifier.withDefaultNamespace("panda"));
        return helper.spawn(type, pos);
    }

    /**
     * Feeds {@code count} new pandas: notes each right-click like the real use-entity event, takes one bamboo as
     * vanilla does when the panda accepts it, and resolves like the end of the server tick.
     */
    private static void feedPandas(GameTestHelper helper, ServerPlayer player, int count) {
        ItemStack before = player.getMainHandItem();
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BAMBOO, 16));
        for (int i = 0; i < count; i++) {
            var panda = spawnPanda(helper, new BlockPos(1, 2, 1));
            net.mavenmc.backpacks.PandaFeeding.noteAttempt(player, InteractionHand.MAIN_HAND, panda);
            player.getMainHandItem().shrink(1);
            net.mavenmc.backpacks.PandaFeeding.resolveAll();
            panda.discard();
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, before);
    }

    @GameTest
    public void pandaCountsOnlyWhenFedAndOnlyOnce(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BAMBOO, 8));
        var panda = spawnPanda(helper, new BlockPos(1, 2, 1));
        net.mavenmc.backpacks.PandaFeeding.noteAttempt(player, InteractionHand.MAIN_HAND, panda);
        net.mavenmc.backpacks.PandaFeeding.resolveAll();
        check(net.mavenmc.backpacks.PandaFeeding.fed(player) == 0, "a refused bamboo counted");
        for (int i = 0; i < 2; i++) {
            net.mavenmc.backpacks.PandaFeeding.noteAttempt(player, InteractionHand.MAIN_HAND, panda);
            player.getMainHandItem().shrink(1);
            net.mavenmc.backpacks.PandaFeeding.resolveAll();
        }
        check(net.mavenmc.backpacks.PandaFeeding.fed(player) == 1, "the same panda counted twice");
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.APPLE, 8));
        var other = spawnPanda(helper, new BlockPos(2, 2, 1));
        net.mavenmc.backpacks.PandaFeeding.noteAttempt(player, InteractionHand.MAIN_HAND, other);
        player.getMainHandItem().shrink(1);
        net.mavenmc.backpacks.PandaFeeding.resolveAll();
        check(net.mavenmc.backpacks.PandaFeeding.fed(player) == 1, "feeding without bamboo counted");
        helper.succeed();
    }

    @GameTest
    public void designsUnlockFromStatsAndKeepTheBackpack(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        new BackpackContainer(backpack).setItem(0, new ItemStack(Items.DIAMOND, 3));
        backpack.set(BackpackSlots.Components.UNLOCKED, 12);
        backpack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Reise"));
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        BackpackMenu menu = (BackpackMenu) player.containerMenu;
        int bamboo = BackpackMenu.SET_DESIGN + BackpackDesign.BAMBOO.ordinal();
        check(menu.customisable(), "a held backpack must be customisable");
        check(!menu.clickMenuButton(player, bamboo), "locked design could be chosen");
        feedPandas(helper, player, 9);
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.BAMBOO) == 9, "bamboo progress wrong");
        check(!menu.clickMenuButton(player, bamboo), "bamboo unlocked with 9 pandas");
        feedPandas(helper, player, 1);
        check(menu.clickMenuButton(player, bamboo), "bamboo design not chosen after 10 pandas");
        ItemStack changed = player.getMainHandItem();
        check(changed.is(BackpackItems.get(BackpackDesign.BAMBOO)), "item in hand not bamboo: " + changed);
        check(BackpackSlots.unlocked(changed) == 12, "unlocks lost on design change");
        check(changed.getHoverName().getString().equals("Reise"), "name lost on design change");
        check(new BackpackContainer(changed).getItem(0).getCount() == 3, "contents lost on design change");
        check(menu.stillValid(player), "menu closed after design change");
        check(menu.design() == BackpackDesign.BAMBOO, "menu does not show the new design");
        menu.getSlot(1).set(new ItemStack(Items.APPLE));
        check(new BackpackContainer(player.getMainHandItem()).getItem(1).is(Items.APPLE), "menu writes into the old stack");

        BackpackBlockEntity placed = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackDesign.LEATHER));
        BackpackBlock.open(player, placed);
        check(!((BackpackMenu) player.containerMenu).customisable(), "placed backpack must not be customisable");
        check(!((BackpackMenu) player.containerMenu).clickMenuButton(player, bamboo), "placed backpack changed its design");
        helper.succeed();
    }

    /** 26.3 has no EntityType constants: entity types are looked up by id. */
    @SuppressWarnings("unchecked")
    private static <T extends net.minecraft.world.entity.Entity> T spawnById(GameTestHelper helper, String id, BlockPos pos) {
        var type = (net.minecraft.world.entity.EntityType<T>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id));
        return helper.spawn(type, pos);
    }

    @GameTest
    public void backpackedDesignChallengesCount(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);

        // Honey: only a full beehive with a glass bottle counts.
        var hive = net.minecraft.world.level.block.Blocks.BEEHIVE.defaultBlockState();
        net.mavenmc.backpacks.DesignChallenges.useBlock(player, new ItemStack(Items.GLASS_BOTTLE), hive);
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.HONEY_JAR) == 0, "empty hive counted");
        var full = hive.setValue(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL,
                net.minecraft.world.level.block.BeehiveBlock.MAX_HONEY_LEVELS);
        net.mavenmc.backpacks.DesignChallenges.useBlock(player, new ItemStack(Items.SHEARS), full);
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.HONEY_JAR) == 0, "shears on a hive counted");
        net.mavenmc.backpacks.DesignChallenges.useBlock(player, new ItemStack(Items.GLASS_BOTTLE), full);
        check(net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.HONEY_JAR), "honey jar not unlocked");

        // Trash can: bone meal from a full composter, 10 times.
        var composter = net.minecraft.world.level.block.Blocks.COMPOSTER.defaultBlockState();
        net.mavenmc.backpacks.DesignChallenges.useBlock(player, ItemStack.EMPTY, composter);
        var ready = composter.setValue(net.minecraft.world.level.block.ComposterBlock.LEVEL,
                net.minecraft.world.level.block.ComposterBlock.READY);
        for (int i = 0; i < 9; i++) {
            net.mavenmc.backpacks.DesignChallenges.useBlock(player, ItemStack.EMPTY, ready);
        }
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.TRASH_CAN) == 9, "composter count wrong");

        // Piglin: counts only when the gold ingot was taken.
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLD_INGOT, 8));
        net.minecraft.world.entity.monster.piglin.Piglin piglin = spawnById(helper, "piglin", new BlockPos(1, 2, 1));
        net.mavenmc.backpacks.DesignChallenges.notePiglin(player, InteractionHand.MAIN_HAND, piglin);
        net.mavenmc.backpacks.DesignChallenges.resolveAll();
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.PIGLIN_PACK) == 0, "refused gold counted");
        net.mavenmc.backpacks.DesignChallenges.notePiglin(player, InteractionHand.MAIN_HAND, piglin);
        player.getMainHandItem().shrink(1);
        net.mavenmc.backpacks.DesignChallenges.resolveAll();
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.PIGLIN_PACK) == 1, "barter not counted");
        piglin.discard();

        // Sheep: shears on a woolly sheep that is sheared afterwards.
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHEARS));
        net.minecraft.world.entity.animal.sheep.Sheep sheep = spawnById(helper, "sheep", new BlockPos(2, 2, 1));
        net.mavenmc.backpacks.DesignChallenges.noteShearing(player, InteractionHand.MAIN_HAND, sheep);
        net.mavenmc.backpacks.DesignChallenges.resolveAll();
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.SHEEP_PLUSH) == 0, "unsheared sheep counted");
        net.mavenmc.backpacks.DesignChallenges.noteShearing(player, InteractionHand.MAIN_HAND, sheep);
        sheep.setSheared(true);
        net.mavenmc.backpacks.DesignChallenges.resolveAll();
        net.mavenmc.backpacks.DesignChallenges.noteShearing(player, InteractionHand.MAIN_HAND, sheep);
        net.mavenmc.backpacks.DesignChallenges.resolveAll();
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.SHEEP_PLUSH) == 1, "shearing count wrong");
        sheep.discard();

        // Buried treasure and wandering trader through the vanilla advancement triggers.
        new net.minecraft.advancements.triggers.LootTableTrigger().trigger(player,
                net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON);
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.MINI_CHEST) == 0, "dungeon chest counted");
        new net.minecraft.advancements.triggers.LootTableTrigger().trigger(player,
                net.minecraft.world.level.storage.loot.BuiltInLootTables.BURIED_TREASURE);
        check(net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.MINI_CHEST), "buried treasure not counted");
        net.minecraft.world.entity.npc.villager.AbstractVillager villager = spawnById(helper, "villager", new BlockPos(1, 2, 2));
        new net.minecraft.advancements.triggers.TradeTrigger().trigger(player, villager, new ItemStack(Items.EMERALD));
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.WANDERING_BAG) == 0, "villager trade counted");
        net.minecraft.world.entity.npc.villager.AbstractVillager trader = spawnById(helper, "wandering_trader", new BlockPos(2, 2, 2));
        new net.minecraft.advancements.triggers.TradeTrigger().trigger(player, trader, new ItemStack(Items.EMERALD));
        check(net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.WANDERING_BAG), "wandering trade not counted");
        villager.discard();
        trader.discard();

        // Statistics: logs, elytra flight (centimetres), Ender Dragon.
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(net.minecraft.world.level.block.Blocks.OAK_LOG), 60);
        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(net.minecraft.world.level.block.Blocks.BIRCH_LOG), 39);
        check(net.mavenmc.backpacks.DesignUnlocks.progress(player, BackpackDesign.CARDBOARD_BOX) == 99, "log count wrong");
        player.awardStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.AVIATE_ONE_CM), 99_999);
        check(!net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.ROCKET), "rocket below 1000 blocks");
        player.awardStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.AVIATE_ONE_CM), 1);
        check(net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.ROCKET), "rocket not unlocked");
        check(!net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.END_CRYSTAL), "end crystal without dragon");

        // Unlock toast: the first check only records, a new design afterwards is reported once.
        ServerPlayer fresh = helper.makeMockServerPlayerInLevel();
        fresh.setGameMode(GameType.SURVIVAL);
        check(net.mavenmc.backpacks.DesignNotifier.check(fresh) == 0, "first check must only record");
        fresh.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(net.minecraft.world.level.block.Blocks.OAK_LOG), 100);
        int reported = net.mavenmc.backpacks.DesignNotifier.check(fresh);
        check(reported == 1 << BackpackDesign.CARDBOARD_BOX.ordinal(), "cardboard box unlock not reported: " + reported);
        check(net.mavenmc.backpacks.DesignNotifier.check(fresh) == 0, "unlock reported twice");

        // Vintage: all 54 slots unlocked on one backpack (EIGENER VORSCHLAG).
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        backpack.set(BackpackSlots.Components.UNLOCKED, BackpackSlots.MAX - 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, backpack);
        player.giveExperienceLevels(10);
        BackpackItem.open(player, InteractionHand.MAIN_HAND);
        check(!net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.VINTAGE), "vintage too early");
        check(player.containerMenu.clickMenuButton(player, BackpackMenu.UNLOCK_NEXT), "last slot not unlocked");
        check(net.mavenmc.backpacks.DesignUnlocks.unlocked(player, BackpackDesign.VINTAGE), "vintage not unlocked at 54");
        helper.succeed();
    }

    @GameTest
    public void pickBlockTakesTheBlockOutOfTheBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        new BackpackContainer(backpack).setItem(2, new ItemStack(Items.STONE, 10));
        ServerPlayer player = survivalWearing(helper, backpack);
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.DIRT, 1));
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
        player.connection.handlePickItemFromBlock(new ServerboundPickItemFromBlockPacket(pos, false));
        ItemStack selected = player.getInventory().getSelectedItem();
        check(selected.is(Items.STONE) && selected.getCount() == 10, "stone is not selected in the hotbar: " + selected);
        ItemStack swapped = new BackpackContainer(BackSlot.worn(player)).getItem(2);
        check(swapped.is(Items.DIRT), "the hotbar item did not go into the backpack: " + swapped);
        helper.succeed();
    }

    @GameTest
    public void recipeBookUsesItemsFromTheBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
        new BackpackContainer(backpack).setItem(0, new ItemStack(Items.OAK_LOG, 3));
        ServerPlayer player = survivalWearing(helper, backpack);
        RecipeHolder<?> planks = helper.getLevel().getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace("oak_planks")))
                .orElseThrow();
        StackedItemContents available = new StackedItemContents();
        player.getInventory().fillStackedContents(available);
        check(available.canCraft(planks.value(), null), "recipe book does not count the backpack logs");
        player.inventoryMenu.handlePlacement(false, false, planks, helper.getLevel(), player.getInventory());
        boolean inGrid = false;
        for (int i = 1; i <= 4; i++) {
            inGrid |= player.inventoryMenu.getSlot(i).getItem().is(Items.OAK_LOG);
        }
        check(inGrid, "no log was placed in the crafting grid");
        ItemStack left = new BackpackContainer(BackSlot.worn(player)).getItem(0);
        check(left.getCount() == 2, "log was not taken from the backpack: " + left);
        helper.succeed();
    }

    @GameTest
    public void quiverAndToolBeltRecipes(GameTestHelper helper) {
        // Recipes as in Simple Quiver and gigaherz's Tool Belt (owner 2026-12-11).
        ItemStack l = new ItemStack(Items.LEATHER);
        ItemStack s = new ItemStack(Items.STRING);
        ItemStack i = new ItemStack(Items.IRON_INGOT);
        ItemStack e = ItemStack.EMPTY;
        checkRecipe(helper, java.util.List.of(l, s, l, l, s, l, l, l, l), "quiver");
        checkRecipe(helper, java.util.List.of(s, l, s, l, e, l, l, i, l), "tool_belt");
        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, java.util.List<ItemStack> grid, String result) {
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid);
        var recipe = helper.getLevel().recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                input, helper.getLevel());
        check(recipe.isPresent() && recipe.get().id().identifier().equals(TrueBackpacks.id(result)),
                "no " + result + " recipe for this grid: " + recipe.map(r -> r.id().identifier().toString()).orElse("none"));
    }

    @GameTest
    public void shotArrowsGoIntoTheQuiver(GameTestHelper helper) {
        // A shot arrow lying on the ground goes into the quiver when it holds that type (AbstractArrowMixin).
        ServerPlayer player = survivalWearing(helper, quiverWith(new ItemStack(Items.ARROW, 10)));
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 1.5)));
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("arrow"));
        var arrow = (net.minecraft.world.entity.projectile.arrow.AbstractArrow) type.create(helper.getLevel(),
                net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        arrow.setPos(player.getX(), player.getY(), player.getZ());
        arrow.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.ALLOWED;
        arrow.setNoPhysics(true);
        helper.getLevel().addFreshEntity(arrow);
        arrow.playerTouch(player);
        check(Quiver.count(BackSlot.worn(player)) == 11, "the shot arrow did not go into the quiver: "
                + Quiver.count(BackSlot.worn(player)));
        check(!player.getInventory().contains(new ItemStack(Items.ARROW)), "the shot arrow went into the inventory");
        helper.succeed();
    }

    @GameTest
    public void benchmarkQuiver(GameTestHelper helper) {
        // Hot paths of the modules rework (0.6.0): ammunition lookup per shot and the quiver check per picked-up item.
        ItemStack quiver = quiverWith(new ItemStack(Items.ARROW, 64), new ItemStack(Items.SPECTRAL_ARROW, 64),
                new ItemStack(Items.ARROW, 64), new ItemStack(Items.TIPPED_ARROW, 64), new ItemStack(Items.ARROW, 64),
                new ItemStack(Items.SPECTRAL_ARROW, 64), new ItemStack(Items.ARROW, 64), new ItemStack(Items.TIPPED_ARROW, 64),
                new ItemStack(Items.ARROW, 63));
        ServerPlayer player = survivalWearing(helper, quiver);
        Quiver.select(player, 3);
        java.util.function.Predicate<ItemStack> arrows = stack -> stack.is(net.minecraft.tags.ItemTags.ARROWS);
        int rounds = 20_000;
        for (int i = 0; i < 2_000; i++) {
            Quiver.findAmmo(player, arrows);
        }
        long start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            Quiver.findAmmo(player, arrows);
        }
        double ammoMicros = (System.nanoTime() - start) / 1000.0 / rounds;
        // Pickup check with a full quiver of other types: the worst case for an item that does not fit.
        ItemStack feather = new ItemStack(Items.FEATHER);
        ItemStack arrow = new ItemStack(Items.ARROW);
        for (int i = 0; i < 2_000; i++) {
            Quiver.pickUp(player, feather.copy());
        }
        start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            Quiver.pickUp(player, feather.copy());
        }
        double otherMicros = (System.nanoTime() - start) / 1000.0 / rounds;
        start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            Quiver.pickUp(player, arrow.copy());
        }
        double arrowMicros = (System.nanoTime() - start) / 1000.0 / rounds;
        org.slf4j.LoggerFactory.getLogger("true_backpacks/benchmark").info(
                "[benchmark] True Backpacks: quiver ammo lookup {} us per shot; quiver pickup check {} us per other item,"
                        + " {} us per arrow (full quiver, 9 stacks)",
                String.format(java.util.Locale.ROOT, "%.3f", ammoMicros),
                String.format(java.util.Locale.ROOT, "%.3f", otherMicros),
                String.format(java.util.Locale.ROOT, "%.3f", arrowMicros));
        check(ammoMicros < 1000 && otherMicros < 1000 && arrowMicros < 1000, "quiver hot paths too slow");
        helper.succeed();
    }

    @GameTest
    public void benchmarkPickup(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.NETHERITE));
        backpack.set(BackpackSlots.Components.UNLOCKED, BackpackSlots.MAX);
        BackpackContainer fill = new BackpackContainer(backpack);
        for (int i = 0; i < BackpackSlots.MAX; i++) {
            fill.setItem(i, new ItemStack(i % 2 == 0 ? Items.COBBLESTONE : Items.DIRT, 32));
        }
        ServerPlayer player = wearing(helper, backpack);
        int rounds = 20_000;
        for (int i = 0; i < 2_000; i++) {
            BackpackPickup.insert(player, new ItemStack(Items.FEATHER));
        }
        long start = System.nanoTime();
        for (int i = 0; i < rounds; i++) {
            BackpackPickup.insert(player, new ItemStack(Items.FEATHER));
        }
        double pickupMicros = (System.nanoTime() - start) / 1000.0 / rounds;

        // Magnet without a module: the per-tick check every wearer pays (worn backpack + bays bits).
        int magnetRounds = 20_000;
        for (int i = 0; i < 2_000; i++) {
            BackpackMagnet.pullItems(player);
        }
        start = System.nanoTime();
        for (int i = 0; i < magnetRounds; i++) {
            BackpackMagnet.pullItems(player);
        }
        double magnetOffMicros = (System.nanoTime() - start) / 1000.0 / magnetRounds;

        // Magnet on with 64 item entities in range: entity query plus one velocity update each.
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        for (int i = 0; i < 64; i++) {
            net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
                    player.getX() + 1 + (i % 8) * 0.5, player.getY() + 0.5, player.getZ() + 1 + (i / 8) * 0.5,
                    new ItemStack(Items.DIRT));
            item.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(item);
        }
        BackpackModule.setBays(BackSlot.worn(player), BackpackModule.unlock(0, BackpackModule.MAGNET));
        BackpackModule.install(BackSlot.worn(player), BackpackModule.MAGNET, new ItemStack(Items.COMPASS));
        int pulled = BackpackMagnet.pullItems(player);
        // Item entities of one kind may merge on spawn, so the count can be a little below 64; it is logged.
        check(pulled >= 48, "magnet benchmark expected about 64 items in range, got " + pulled);
        int busyRounds = 2_000;
        for (int i = 0; i < 200; i++) {
            BackpackMagnet.pullItems(player);
        }
        start = System.nanoTime();
        for (int i = 0; i < busyRounds; i++) {
            BackpackMagnet.pullItems(player);
        }
        double magnetBusyMicros = (System.nanoTime() - start) / 1000.0 / busyRounds;

        // Design unlock check (once per second per player): progress of all 15 designs from statistics and counters.
        net.mavenmc.backpacks.DesignNotifier.check(player);
        int unlockRounds = 2_000;
        for (int i = 0; i < 200; i++) {
            net.mavenmc.backpacks.DesignNotifier.check(player);
        }
        start = System.nanoTime();
        for (int i = 0; i < unlockRounds; i++) {
            net.mavenmc.backpacks.DesignNotifier.check(player);
        }
        double unlockMicros = (System.nanoTime() - start) / 1000.0 / unlockRounds;
        org.slf4j.LoggerFactory.getLogger("true_backpacks/benchmark").info(
                "[benchmark] True Backpacks: design unlock check {} us per player and second (15 designs)",
                String.format(java.util.Locale.ROOT, "%.3f", unlockMicros));
        check(unlockMicros < 1000, "design unlock check too slow");
        org.slf4j.LoggerFactory.getLogger("true_backpacks/benchmark").info(
                "[benchmark] True Backpacks: pickup check {} us per item (full 54-slot backpack, no matching stack);"
                        + " magnet off {} us per player and run; magnet on with {} items {} us per player and run",
                String.format(java.util.Locale.ROOT, "%.3f", pickupMicros),
                String.format(java.util.Locale.ROOT, "%.3f", magnetOffMicros), pulled,
                String.format(java.util.Locale.ROOT, "%.3f", magnetBusyMicros));
        // Generous guards for shared CI machines: 1 ms per pickup, 0.05 ms idle magnet check, 2 ms busy magnet run.
        check(pickupMicros < 1000, "backpack pickup too slow");
        check(magnetOffMicros < 50, "idle magnet check too slow");
        check(magnetBusyMicros < 2000, "magnet run too slow");
        helper.succeed();
    }
}
