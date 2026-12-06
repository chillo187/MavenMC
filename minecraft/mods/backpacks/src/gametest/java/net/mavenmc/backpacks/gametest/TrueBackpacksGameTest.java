package net.mavenmc.backpacks.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.backpacks.BackpackContainer;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackMenu;
import net.mavenmc.backpacks.BackpackTier;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.BackpackBlock;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackBlockEntity;
import net.mavenmc.backpacks.WornBackpackSlot;
import net.mavenmc.backpacks.BackpackPickup;
import net.mavenmc.backpacks.WornBackpackContainer;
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

    private static ItemStack filledBackpack(BackpackTier tier) {
        ItemStack backpack = new ItemStack(BackpackItems.get(tier));
        BackpackContainer container = new BackpackContainer(backpack, tier.slots());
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
        BackpackBlockEntity backpack = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackTier.NETHERITE));
        check(backpack.getContainerSize() == BackpackTier.NETHERITE.slots(), "wrong size");
        check(backpack.getItem(3).is(Items.FEATHER) && backpack.getItem(3).getCount() == 7, "contents lost when placing");
        check(!backpack.canPlaceItem(0, new ItemStack(BackpackItems.get(BackpackTier.LEATHER))), "hopper could insert a backpack");
        check(helper.getBlockState(new BlockPos(1, 1, 1)).getValue(BackpackBlock.FACING) == Direction.NORTH, "wrong facing");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BackpackBlock.open(player, backpack);
        check(player.containerMenu instanceof BackpackMenu menu && menu.getRowCount() == BackpackTier.NETHERITE.rows(),
                "placed backpack did not open");
        helper.succeed();
    }

    @GameTest
    public void miningPutsTheBackpackIntoTheInventory(GameTestHelper helper) {
        placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackTier.BAMBOO));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(1, 1, 1)));
        helper.assertBlockNotPresent(BackpackBlocks.get(BackpackTier.BAMBOO), new BlockPos(1, 1, 1));
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(BackpackItems.get(BackpackTier.BAMBOO)));
        boolean found = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(BackpackItems.get(BackpackTier.BAMBOO))) {
                found = new BackpackContainer(stack, BackpackTier.BAMBOO.slots()).getItem(3).getCount() == 7;
            }
        }
        check(found, "mined backpack (with contents) is not in the inventory, slot " + slot);
        helper.succeed();
    }

    @GameTest
    public void sneakPickUpPutsTheBackpackIntoTheHand(GameTestHelper helper) {
        BackpackBlockEntity backpack = placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackTier.TURTLE_SHELL));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        BackpackBlock.pickUp(player, backpack);
        helper.assertBlockNotPresent(BackpackBlocks.get(BackpackTier.TURTLE_SHELL), new BlockPos(1, 1, 1));
        ItemStack held = player.getMainHandItem();
        check(held.is(BackpackItems.get(BackpackTier.TURTLE_SHELL)), "backpack is not in the hand");
        check(new BackpackContainer(held, BackpackTier.TURTLE_SHELL.slots()).getItem(3).getCount() == 7, "contents lost");
        helper.succeed();
    }

    @GameTest
    public void removedBackpackDropsWithContents(GameTestHelper helper) {
        placed(helper, new BlockPos(1, 1, 1), filledBackpack(BackpackTier.LEATHER));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().removeBlock(pos, false);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2));
        check(drops.size() == 1 && drops.getFirst().getItem().is(BackpackItems.get(BackpackTier.LEATHER)),
                "expected exactly one dropped backpack, got " + drops.size());
        check(new BackpackContainer(drops.getFirst().getItem(), BackpackTier.LEATHER.slots()).getItem(3).getCount() == 7,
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
        ServerPlayer player = wearing(helper, filledBackpack(BackpackTier.LEATHER));
        ItemEntity feathers = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.FEATHER, 3));
        helper.getLevel().addFreshEntity(feathers);
        feathers.playerTouch(player);
        ItemStack worn = BackSlot.worn(player);
        check(new BackpackContainer(worn, BackpackTier.LEATHER.slots()).getItem(3).getCount() == 10,
                "feathers did not go into the backpack stack");
        check(feathers.isRemoved(), "item entity still there");
        check(player.getInventory().findSlotMatchingItem(new ItemStack(Items.FEATHER)) == -1, "feathers went into the inventory");
        helper.succeed();
    }

    @GameTest
    public void fullInventoryUsesFreeBackpackSlots(GameTestHelper helper) {
        ServerPlayer player = wearing(helper, new ItemStack(BackpackItems.get(BackpackTier.BAMBOO)));
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        }
        ItemEntity diamonds = new ItemEntity(helper.getLevel(), player.getX(), player.getY(), player.getZ(), new ItemStack(Items.DIAMOND, 2));
        helper.getLevel().addFreshEntity(diamonds);
        diamonds.playerTouch(player);
        ItemStack slot0 = new BackpackContainer(BackSlot.worn(player), BackpackTier.BAMBOO.slots()).getItem(0);
        check(slot0.is(Items.DIAMOND) && slot0.getCount() == 2, "diamonds did not go into a free backpack slot");
        helper.succeed();
    }

    @GameTest
    public void inventoryMenuShowsTheWornBackpack(GameTestHelper helper) {
        ServerPlayer player = wearing(helper, filledBackpack(BackpackTier.LEATHER));
        player.inventoryMenu.broadcastChanges();
        int panelSlots = 0;
        Slot feathers = null;
        Slot beyond = null;
        for (int i = 0; i < player.inventoryMenu.slots.size(); i++) {
            Slot slot = player.inventoryMenu.slots.get(i);
            check(slot.index == i, "slot " + i + " has index " + slot.index);
            if (slot instanceof WornBackpackSlot) {
                panelSlots++;
                if (slot.getContainerSlot() == 3) {
                    feathers = slot;
                } else if (slot.getContainerSlot() == BackpackTier.LEATHER.slots()) {
                    beyond = slot;
                }
            }
        }
        check(panelSlots == BackpackTier.NETHERITE.slots(), "inventory menu has " + panelSlots + " panel slots");
        check(feathers != null && feathers.isActive() && feathers.getItem().is(Items.FEATHER) && feathers.getItem().getCount() == 7,
                "panel does not show the backpack contents");
        check(beyond != null && !beyond.isActive(), "panel slot beyond the leather backpack is active");
        feathers.setByPlayer(ItemStack.EMPTY);
        check(new BackpackContainer(BackSlot.worn(player), BackpackTier.LEATHER.slots()).getItem(3).isEmpty(),
                "taking from the panel did not change the backpack");
        helper.succeed();
    }

    /**
     * Benchmark (B5, docs/benchmarks): the per-pickup cost of the backpack check and the cost of reading all panel
     * slots once (what the inventory menu sync does every tick), with a full netherite backpack as the worst case.
     */
    private static ServerPlayer survivalWearing(GameTestHelper helper, ItemStack backpack) {
        ServerPlayer player = wearing(helper, backpack);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest
    public void bowUsesArrowsFromTheWornBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        new BackpackContainer(backpack, BackpackTier.LEATHER.slots()).setItem(5, new ItemStack(Items.ARROW, 5));
        ServerPlayer player = survivalWearing(helper, backpack);
        ItemStack bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        check(player.getProjectile(bow).is(Items.ARROW), "bow does not see the arrows in the backpack");
        Items.BOW.releaseUsing(bow, helper.getLevel(), player, bow.getUseDuration(player) - 20);
        ItemStack left = new BackpackContainer(BackSlot.worn(player), BackpackTier.LEATHER.slots()).getItem(5);
        check(left.is(Items.ARROW) && left.getCount() == 4, "arrow was not taken from the backpack: " + left);
        player.getInventory().setItem(9, new ItemStack(Items.SPECTRAL_ARROW, 1));
        check(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "inventory arrows must come first");
        helper.succeed();
    }

    @GameTest
    public void pickBlockTakesTheBlockOutOfTheBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        new BackpackContainer(backpack, BackpackTier.LEATHER.slots()).setItem(2, new ItemStack(Items.STONE, 10));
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
        ItemStack swapped = new BackpackContainer(BackSlot.worn(player), BackpackTier.LEATHER.slots()).getItem(2);
        check(swapped.is(Items.DIRT), "the hotbar item did not go into the backpack: " + swapped);
        helper.succeed();
    }

    @GameTest
    public void recipeBookUsesItemsFromTheBackpack(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.LEATHER));
        new BackpackContainer(backpack, BackpackTier.LEATHER.slots()).setItem(0, new ItemStack(Items.OAK_LOG, 3));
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
        ItemStack left = new BackpackContainer(BackSlot.worn(player), BackpackTier.LEATHER.slots()).getItem(0);
        check(left.getCount() == 2, "log was not taken from the backpack: " + left);
        helper.succeed();
    }

    @GameTest
    public void benchmarkPickupAndPanel(GameTestHelper helper) {
        ItemStack backpack = new ItemStack(BackpackItems.get(BackpackTier.NETHERITE));
        BackpackContainer fill = new BackpackContainer(backpack, BackpackTier.NETHERITE.slots());
        for (int i = 0; i < BackpackTier.NETHERITE.slots(); i++) {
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

        WornBackpackContainer panel = new WornBackpackContainer(player);
        long sum = 0;
        start = System.nanoTime();
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < WornBackpackContainer.MAX_SLOTS; i++) {
                sum += panel.getItem(i).getCount();
            }
        }
        double panelMicros = (System.nanoTime() - start) / 1000.0 / rounds;
        org.slf4j.LoggerFactory.getLogger("true_backpacks/benchmark").info(
                "[benchmark] True Backpacks: pickup check {} us per item (full netherite backpack, no matching stack), "
                        + "panel read {} us per tick (54 slots), checksum {}",
                String.format(java.util.Locale.ROOT, "%.3f", pickupMicros),
                String.format(java.util.Locale.ROOT, "%.3f", panelMicros), sum);
        // Generous guard for shared CI machines: 1 ms per pickup, 0.5 ms per panel read.
        check(pickupMicros < 1000 && panelMicros < 500, "backpack hot paths too slow");
        helper.succeed();
    }
}
