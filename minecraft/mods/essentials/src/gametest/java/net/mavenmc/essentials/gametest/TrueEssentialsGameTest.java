package net.mavenmc.essentials.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.building.ArmorStands;
import net.mavenmc.essentials.building.Bookshelves;
import net.mavenmc.essentials.building.Climbing;
import net.mavenmc.essentials.building.ItemFrames;
import net.mavenmc.essentials.inventory.InventoryAction;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.inventory.InventoryActions;
import net.mavenmc.essentials.inventory.MenuSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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

    /** Package B1: hide item frames with a glass pane; empty frames show up. */
    @GameTest
    public void itemFramesHide(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        BlockPos wall = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        ItemFrame frame = new ItemFrame(helper.getLevel(), wall.north(), Direction.NORTH);
        helper.getLevel().addFreshEntity(frame);
        frame.setItem(new ItemStack(Items.DIAMOND));

        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_PANE, 2));
        check(ItemFrames.use(player, helper.getLevel(), InteractionHand.MAIN_HAND, frame).consumesAction(), "the glass pane was not used");
        check(frame.isInvisible() && player.getMainHandItem().getCount() == 1, "the frame is not hidden or the pane not used up");
        frame.setItem(ItemStack.EMPTY);
        check(!frame.isInvisible(), "an empty hidden frame stays invisible");
        frame.setItem(new ItemStack(Items.EMERALD));
        check(frame.isInvisible(), "the frame does not hide again with an item");
        // Everything else is vanilla: a plain right click with an empty hand turns the item.
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(ItemFrames.use(player, helper.getLevel(), InteractionHand.MAIN_HAND, frame) == InteractionResult.PASS, "a plain click is not vanilla");
        frame.discard();
        helper.succeed();
    }

    /** Package B2: free ladders, extending downwards, climbable upright chains. */
    @GameTest
    public void laddersAndChains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        check(ladder.canSurvive(level, ground.above()), "a ladder cannot stand on a block");
        check(!ladder.canSurvive(level, ground.above(3)), "a ladder floats in the air");
        level.setBlockAndUpdate(ground.above(3), ladder);
        check(ladder.canSurvive(level, ground.above(2)), "a ladder cannot hang under a ladder");

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LADDER, 4));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground.above(3)), Direction.NORTH, ground.above(3), false);
        check(Climbing.use(player, level, InteractionHand.MAIN_HAND, hit).consumesAction(), "extending the ladder failed");
        check(level.getBlockState(ground.above(2)).is(Blocks.LADDER) && player.getMainHandItem().getCount() == 3, "no ladder below");
        // The block below goes: a free ladder standing on it falls, the hanging one stays.
        level.setBlockAndUpdate(ground.above(3), Blocks.AIR.defaultBlockState());
        check(level.getBlockState(ground.above(2)).isAir(), "a free ladder stays without anything holding it");

        BlockPos chain = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(chain, Blocks.IRON_CHAIN.defaultBlockState());
        player.setShiftKeyDown(false);
        player.teleportTo(chain.getX() + 0.5, chain.getY(), chain.getZ() + 0.5);
        check(player.onClimbable(), "an upright chain cannot be climbed");
        level.setBlockAndUpdate(chain, Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        check(!player.onClimbable(), "a lying chain can be climbed");
        helper.succeed();
    }

    /** Package B3: fences join walls, other fences and panes. */
    @GameTest
    public void fencesConnect(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos fence = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(fence.east(), Blocks.COBBLESTONE_WALL.defaultBlockState());
        level.setBlockAndUpdate(fence.west(), Blocks.NETHER_BRICK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(fence.north(), Blocks.GLASS_PANE.defaultBlockState());
        level.setBlockAndUpdate(fence, Blocks.OAK_FENCE.defaultBlockState());
        BlockState shaped = Block.updateFromNeighbourShapes(Blocks.OAK_FENCE.defaultBlockState(), level, fence);
        check(shaped.getValue(FenceBlock.EAST) && shaped.getValue(FenceBlock.WEST) && shaped.getValue(FenceBlock.NORTH),
                "the fence does not join wall, nether fence and pane: " + shaped);
        check(level.getBlockState(fence.east()).getValue(BlockStateProperties.WEST_WALL) != WallSide.NONE, "the wall does not join the fence");
        check(level.getBlockState(fence.north()).getValue(IronBarsBlock.SOUTH), "the pane does not join the fence");
        helper.succeed();
    }

    /** Package B4: a placed stand has arms; Shift + right click with an empty hand switches through the Bedrock poses. */
    @GameTest
    public void armorStandsGetArmsAndPoses(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(ground, Blocks.STONE.defaultBlockState());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ARMOR_STAND));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false);
        check(player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(), "no stand placed");
        List<ArmorStand> stands = level.getEntitiesOfClass(ArmorStand.class, new AABB(ground).inflate(2));
        check(stands.size() == 1 && stands.getFirst().showArms(), "the placed stand has no arms: " + stands);
        ArmorStand stand = stands.getFirst();

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        for (int pose = 1; pose <= ArmorStands.POSES.size(); pose++) {
            check(ArmorStands.use(player, level, InteractionHand.MAIN_HAND, stand).consumesAction(), "Shift + right click did nothing");
            ArmorStands.Pose expected = ArmorStands.POSES.get(pose % ArmorStands.POSES.size());
            check(stand.getRightArmPose().equals(expected.rightArm()) && stand.getLeftLegPose().equals(expected.leftLeg()),
                    "pose " + expected.id() + " not applied: " + stand.getRightArmPose());
        }
        player.setShiftKeyDown(false);
        check(ArmorStands.use(player, level, InteractionHand.MAIN_HAND, stand) == InteractionResult.PASS, "a plain click is not vanilla");
        stand.discard();
        helper.succeed();
    }

    /** Package B5: bookshelves of every wood power the enchanting table and drop three books; chiseled shelves send books. */
    @GameTest
    public void bookshelvesOfEveryWood(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        check(Bookshelves.all().size() == 11, "bookshelves: " + Bookshelves.all().size());
        BlockPos table = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        for (Block shelf : Bookshelves.all()) {
            level.setBlockAndUpdate(table.offset(2, 0, 0), shelf.defaultBlockState());
            check(EnchantingTableBlock.isValidBookShelf(level, table, new BlockPos(2, 0, 0)), shelf + " gives no enchanting power");
        }
        BlockPos shelf = table.offset(2, 0, 0);
        level.destroyBlock(shelf, true);
        int books = level.getEntitiesOfClass(ItemEntity.class, new AABB(shelf).inflate(1)).stream()
                .filter(item -> item.getItem().is(Items.BOOK)).mapToInt(item -> item.getItem().getCount()).sum();
        check(books == 3, "a broken bookshelf dropped " + books + " books");

        BlockPos chiseled = table.offset(0, 0, 2);
        level.setBlockAndUpdate(chiseled, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        ChiseledBookShelfBlockEntity entity = (ChiseledBookShelfBlockEntity) level.getBlockEntity(chiseled);
        entity.setItem(2, new ItemStack(Items.ENCHANTED_BOOK));
        check(entity.getUpdatePacket() != null && entity.getUpdateTag(level.registryAccess()).toString().contains("enchanted_book"),
                "a chiseled bookshelf does not send its books");
        check(Bookshelves.chiseled().size() == 11, "chiseled bookshelves: " + Bookshelves.chiseled().size());
        for (Block wood : Bookshelves.chiseled()) {
            level.setBlockAndUpdate(chiseled, wood.defaultBlockState());
            check(level.getBlockEntity(chiseled) instanceof ChiseledBookShelfBlockEntity, wood + " has no chiseled bookshelf block entity");
            ((ChiseledBookShelfBlockEntity) level.getBlockEntity(chiseled)).setItem(0, new ItemStack(Items.BOOK));
            check(level.getBlockState(chiseled).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.SLOT_0_OCCUPIED),
                    wood + " does not show a book in slot 0");
        }
        helper.succeed();
    }

    /** Package G2: armor counts up to 40 instead of 30. */
    @GameTest
    public void armorGoesUpTo40(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        var armor = player.getAttribute(Attributes.ARMOR);
        armor.addTransientModifier(new AttributeModifier(TrueEssentials.id("test_armor"), 35.0, AttributeModifier.Operation.ADD_VALUE));
        check(player.getArmorValue() == 35, "armor 35 became " + player.getArmorValue());
        armor.removeModifier(TrueEssentials.id("test_armor"));
        armor.addTransientModifier(new AttributeModifier(TrueEssentials.id("test_armor"), 55.0, AttributeModifier.Operation.ADD_VALUE));
        check(player.getArmorValue() == 40, "armor 55 became " + player.getArmorValue());
        helper.succeed();
    }

    /** Package B4: the armor stand inventory puts armor and hand items on the stand and switches the pose. */
    @GameTest
    public void armorStandMenu(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        ArmorStand stand = new ArmorStand(helper.getLevel(), at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(stand);
        player.setPos(stand.getX(), stand.getY(), stand.getZ() - 1);
        var menu = new net.mavenmc.essentials.building.ArmorStandMenu(1, player.getInventory(), stand);
        check(!menu.slots.get(0).mayPlace(new ItemStack(Items.IRON_BOOTS)), "boots fit the helmet slot");
        menu.slots.get(0).set(new ItemStack(Items.IRON_HELMET));
        menu.slots.get(5).set(new ItemStack(Items.SHIELD));
        check(stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.IRON_HELMET), "helmet not on the stand");
        check(stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).is(Items.SHIELD), "shield not in the off-hand");
        check(stand.showArms(), "no arms after an item in a hand");
        int before = menu.pose();
        check(menu.clickMenuButton(player, net.mavenmc.essentials.building.ArmorStandMenu.NEXT_POSE), "pose button refused");
        check(menu.pose() != before, "pose did not change");
        player.getInventory().setItem(9, new ItemStack(Items.DIAMOND_CHESTPLATE));
        menu.quickMoveStack(player, 6 + 0);
        check(stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE), "shift click did not equip the chestplate");
        helper.succeed();
    }
}
