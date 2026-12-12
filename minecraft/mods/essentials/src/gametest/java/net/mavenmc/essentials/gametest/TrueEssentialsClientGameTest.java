package net.mavenmc.essentials.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.client.TrueBackpacksClient;
import net.mavenmc.essentials.building.ArmorStands;
import net.mavenmc.essentials.building.Bookshelves;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.client.inventory.ClickRunner;
import net.mavenmc.essentials.client.inventory.ContainerScreenAccess;
import net.mavenmc.essentials.client.marker.NewItemMarks;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.config.RefillSettings;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test for package E1 with real keys and mouse clicks: sort key, buttons, sorting without the mod on the
 * server, text fields, server menus, creative inventory and True Backpacks.
 */
public final class TrueEssentialsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_essentials/client_gametest");
    /** Already in the order of the creative inventory. */
    private static final List<Item> SORTED = List.of(Items.OAK_LOG, Items.STONE, Items.DIRT, Items.APPLE, Items.DIAMOND);

    private SimpleContainer chest = new SimpleContainer(27);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("gamemode survival @a");
            context.runOnClient(client -> client.player.setXRot(-90.0F));
            context.waitTicks(5);

            // 1. Sort key with an open chest: only the chest is sorted.
            fillInventory(world);
            context.waitTicks(140); // the advancement toasts would cover the buttons in the screenshots
            openChest(context, world, Component.translatable("container.chest"));
            dump(context, "chest-before");
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            checkSortedChest(world);
            checkInventoryUnsorted(world, "the key sorted the inventory although a chest is open");
            hover(context, "gui.true_essentials.sort.key");
            dump(context, "chest-sorted");

            // 2. Buttons: sort the inventory, then move matching items and everything in both directions.
            click(context, "gui.true_essentials.sort");
            checkInventorySorted(world);
            click(context, "gui.true_essentials.matching.to_container");
            check(count(world, true, Items.STONE) == 60 && count(world, true, Items.COBBLESTONE) == 0,
                    "matching items did not move into the chest");
            check(count(world, false, Items.COBBLESTONE) == 20, "an item without a match moved");
            dump(context, "chest-matching");
            click(context, "gui.true_essentials.all.to_container");
            check(count(world, true, Items.COBBLESTONE) == 20, "not everything moved into the chest");
            click(context, "gui.true_essentials.all.to_player");
            check(world.getServer().computeOnServer(server -> chest.isEmpty()), "the chest was not emptied");
            close(context);

            // 3. The same with normal clicks, as on a server without True Essentials.
            context.runOnClient(client -> ClickRunner.setIgnoreServer(true));
            fillInventory(world);
            openChest(context, world, Component.translatable("container.chest"));
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            check(context.computeOnClient(client -> ClickRunner.isRunning()), "the server was asked instead of clicking");
            waitForClicks(context);
            checkSortedChest(world);
            click(context, "gui.true_essentials.matching.to_container");
            waitForClicks(context);
            check(count(world, true, Items.STONE) == 60, "matching items did not move with clicks");
            click(context, "gui.true_essentials.all.to_player");
            waitForClicks(context);
            check(world.getServer().computeOnServer(server -> chest.isEmpty()), "the chest was not emptied with clicks");
            check(world.getServer().computeOnServer(server -> {
                for (int i = 0; i < 9; i++) {
                    if (!player(server).getInventory().getItem(i).isEmpty()) {
                        return false;
                    }
                }
                return true;
            }), "items went into the hotbar although the inventory had room");
            world.getServer().runOnServer(server -> player(server).getInventory().clearContent());
            // Closing the screen in the middle of a sort must not lose anything.
            world.getServer().runOnServer(server -> fillChest());
            context.waitTicks(5);
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(2);
            close(context);
            check(!context.computeOnClient(client -> ClickRunner.isRunning()), "sorting went on after closing the chest");
            for (Item item : SORTED) {
                int expected = item == Items.STONE ? 50 : 10;
                int found = count(world, true, item) + count(world, false, item);
                check(found == expected, item + ": " + found + " instead of " + expected + " after closing while sorting");
            }
            context.runOnClient(client -> ClickRunner.setIgnoreServer(false));

            mouseFunctions(context, world);

            // 4. A chest screen that is a menu of the server (own title, not opened at a block) is left alone.
            openChest(context, world, Component.literal("Shop"));
            check(context.computeOnClient(client -> find(client.gui.screen(), "gui.true_essentials.sort.key") == null),
                    "buttons in a server menu");
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            check(world.getServer().computeOnServer(server -> chest.getItem(0).isEmpty()), "a server menu was sorted");
            close(context);

            // 5. Own inventory, also with the recipe book open.
            fillInventory(world);
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() instanceof InventoryScreen);
            context.waitTicks(3);
            dump(context, "inventory");
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            checkInventorySorted(world);
            dump(context, "inventory-sorted");
            close(context);

            autoRefill(context, world);

            newItems(context, world);
            shulkerBoxes(context, world);

            // 6. Typing an "r" in the anvil writes it and sorts nothing.
            fillInventory(world);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = player(server);
                BlockPos pos = player.blockPosition().east(2); // on the ground, a falling anvil would close the screen
                player.level().setBlockAndUpdate(pos, Blocks.ANVIL.defaultBlockState());
                player.openMenu(Blocks.ANVIL.defaultBlockState().getMenuProvider(player.level(), pos));
                player.containerMenu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.gui.screen() instanceof AnvilScreen);
            context.waitTicks(5);
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            check(context.computeOnClient(client -> client.gui.screen() instanceof AnvilScreen screen && screen.isInputCaptured()),
                    "the name field of the anvil does not take the key");
            checkInventoryUnsorted(world, "typing in the anvil sorted the inventory");
            close(context);

            // 7. Creative inventory: sorts only in the tab that shows the inventory.
            fillInventory(world);
            world.getServer().runCommand("gamemode creative @a");
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitFor(client -> client.gui.screen() instanceof CreativeModeInventoryScreen);
            context.waitTicks(3);
            boolean inventoryTab = context.computeOnClient(client -> ((CreativeModeInventoryScreen) client.gui.screen()).isInventoryOpen());
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            if (!inventoryTab) {
                checkInventoryUnsorted(world, "sorted from another creative tab");
            }
            close(context);
            world.getServer().runCommand("gamemode survival @a");
            context.waitTicks(5);

            // 8. True Backpacks: the key uses the backpack's own sort button.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = player(server);
                Item backpack = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("true_backpacks", "leather_backpack"));
                ItemStack stack = new ItemStack(backpack);
                player.setItemSlot(EquipmentSlot.MAINHAND, stack);
                stack.use(player.level(), player, InteractionHand.MAIN_HAND);
                player.containerMenu.getSlot(4).set(new ItemStack(Items.STONE, 5));
                player.containerMenu.getSlot(6).set(new ItemStack(Items.APPLE, 5));
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
            context.waitTicks(5);
            context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
            context.waitTicks(5);
            dump(context, "backpack");
            String first = world.getServer().computeOnServer(server -> player(server).containerMenu.getSlot(0).getItem().toString());
            check(first.contains("apple"), "the key did not sort the backpack: " + first);
            close(context);
            newItemsInBackpack(context, world);

            armorStandPoses(context, world);
            bookshelves(context, world);
            gameplay(context, world);

            LOGGER.info("[client-gametest] True Essentials: key, buttons, clicks, server menu, auto refill, new items (also in the backpack), shulker boxes, armor stand poses, bookshelves, gameplay, anvil, creative and backpack checked");
        }
    }

    /** Package E4: items that really lie on the ground and are picked up. */
    private static void newItems(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            var inventory = player(server).getInventory();
            inventory.clearContent();
            for (int slot = 0; slot < 9; slot++) {
                if (slot != 3) {
                    inventory.setItem(slot, new ItemStack(Items.BOWL, 64));
                }
            }
            inventory.setItem(20, new ItemStack(Items.STONE, 10));
        });
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(30);
        check(marked(context).isEmpty(), "items that were not picked up have a star: " + marked(context));

        // The first one lands in the free hotbar slot, the second in the inventory, the third on an existing stack.
        for (ItemStack stack : List.of(new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.STONE, 5))) {
            world.getServer().runOnServer(server -> {
                ServerPlayer player = player(server);
                ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy());
                item.setNoPickUpDelay();
                player.level().addFreshEntity(item);
            });
            context.waitTicks(8);
        }
        expectSlot(world, 3, "1 minecraft:golden_apple", "free hotbar slot");
        expectSlot(world, 9, "3 minecraft:diamond", "first inventory slot");
        expectSlot(world, 20, "15 minecraft:stone", "existing stack");
        check(marked(context).equals(List.of(3, 9)), "stars after picking up: " + marked(context));
        dump(context, "marks-hotbar", true);

        // Sorting puts the stone first; the star goes with the diamonds.
        context.getInput().setCursorPos(2, 2);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() instanceof InventoryScreen);
        context.getInput().setCursorPos(2, 2);
        context.waitTicks(3);
        context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
        context.waitTicks(6);
        expectSlot(world, 10, "3 minecraft:diamond", "diamonds after sorting");
        check(marked(context).equals(List.of(3, 10)), "stars after sorting: " + marked(context));
        dump(context, "marks-inventory");

        // Moving the mouse over the item removes its star, selecting the hotbar slot the other one.
        hoverSlot(context, 10);
        check(marked(context).equals(List.of(3)), "stars after hovering: " + marked(context));
        context.getInput().setCursorPos(2, 2);
        close(context);
        check(marked(context).equals(List.of(3)), "stars after closing: " + marked(context));
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(3));
        context.waitTicks(3);
        check(marked(context).isEmpty(), "stars after selecting: " + marked(context));
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(3);
    }

    private static ItemStack mendingBook(net.minecraft.server.MinecraftServer server) {
        var mending = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.MENDING);
        return net.minecraft.world.item.enchantment.EnchantmentHelper.createBook(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(mending, 1));
    }

    /** Packages G1 to G3: hunger bar with saturation and held food, golden armor bar, loot beams – for the screenshots. */
    private static void gameplay(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 20");
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getInventory().clearContent();
            player.getFoodData().setFoodLevel(13);
            player.getFoodData().setSaturation(5.0F);
            player.getFoodData().addExhaustion(2.0F);
            player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).addTransientModifier(
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.mavenmc.essentials.TrueEssentials.id("test_armor"), 33.0,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
            player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.COOKED_BEEF, 5));
            var level = player.level();
            double x = player.getX();
            double z = player.getZ() + 4;
            // From the left of the screen (+x when looking south): useful, epic, rare (under the crosshair), legendary, none.
            ItemStack[] loot = {new ItemStack(Items.DIRT, 12), new ItemStack(Items.NETHER_STAR), new ItemStack(Items.DIAMOND, 3),
                new ItemStack(Items.NETHERITE_INGOT), new ItemStack(Items.GOLD_INGOT)};
            for (int i = 0; i < loot.length; i++) {
                ItemEntity item = new ItemEntity(level, x - 3 + i * 1.5, player.getY(), z, loot[i]);
                item.setPickUpDelay(32767);
                item.setDeltaMovement(0, 0, 0);
                item.addTag("te_loot");
                level.addFreshEntity(item);
            }
        });
        context.waitTicks(40);
        boolean armor = context.computeOnClient(client -> client.player.getArmorValue() == 33);
        check(armor, "the client does not see armor 33");
        String beams = context.computeOnClient(client -> {
            StringBuilder out = new StringBuilder();
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof ItemEntity item) {
                    out.append(item.getItem().getItem()).append(' ').append(item.getItem().getRarity()).append(' ')
                            .append(Integer.toHexString(net.mavenmc.essentials.client.beam.Beams.colourFor(item.getItem(), 0))).append("; ");
                }
            }
            return out.toString();
        });
        System.out.println("[te-beams] " + beams);
        check(beams.contains("diamond RARE ff3fa9ff") || beams.contains("diamond COMMON ff3fa9ff"), "diamond beam not blue: " + beams);
        check(beams.contains("dirt COMMON ffffffff;"), "dirt has no white beam (default every item): " + beams);
        boolean foodLine = context.computeOnClient(client -> new ItemStack(Items.COOKED_BEEF).getTooltipLines(
                net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player, net.minecraft.world.item.TooltipFlag.NORMAL).stream()
                .anyMatch(line -> line instanceof net.mavenmc.essentials.client.food.FoodTooltip.Line));
        check(foodLine, "steak tooltip has no food values line");
        dump(context, "gameplay-hud", true);
        // Armor 33 and 34 of 40 health in the three displays (package G2).
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).addTransientModifier(
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(net.mavenmc.essentials.TrueEssentials.id("test_health"), 20.0,
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
            player.setHealth(34.0F);
        });
        for (net.mavenmc.essentials.config.BarDisplay mode : net.mavenmc.essentials.config.BarDisplay.values()) {
            context.runOnClient(client -> TrueEssentialsClient.CONFIG.save(TrueEssentialsClient.CONFIG.get().with(
                    TrueEssentialsClient.CONFIG.get().gameplay().withArmorDisplay(mode).withHeartDisplay(mode))));
            context.waitTicks(5);
            dump(context, "bars-" + mode.name().toLowerCase(java.util.Locale.ROOT), true);
        }
        context.runOnClient(client -> TrueEssentialsClient.CONFIG.save(TrueEssentialsClient.CONFIG.get().with(
                TrueEssentialsClient.CONFIG.get().gameplay().withArmorDisplay(net.mavenmc.essentials.config.BarDisplay.GOLDEN)
                        .withHeartDisplay(net.mavenmc.essentials.config.BarDisplay.CLASSIC))));
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).removeModifier(
                    net.mavenmc.essentials.TrueEssentials.id("test_health"));
            player.setHealth(20.0F);
        });
        world.getServer().runCommand("time set midnight");
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 18");
        context.waitTicks(10);
        dump(context, "loot-beams");
        // The glowing mode for shader packs, forced (no shader pack in the test): beams, glow and motes still drawn.
        context.runOnClient(client -> TrueEssentialsClient.CONFIG.save(TrueEssentialsClient.CONFIG.get().with(
                TrueEssentialsClient.CONFIG.get().beams().withShaderMode(net.mavenmc.essentials.config.BeamShaderMode.ON))));
        context.waitTicks(40);
        dump(context, "loot-beams-glowing");
        context.runOnClient(client -> TrueEssentialsClient.CONFIG.save(TrueEssentialsClient.CONFIG.get().with(
                TrueEssentialsClient.CONFIG.get().beams().withShaderMode(net.mavenmc.essentials.config.BeamShaderMode.AUTO))));
        context.runOnClient(client -> client.gui.setScreen(new net.mavenmc.essentials.client.beam.LootBeamScreen(null)));
        context.waitTicks(5);
        dump(context, "loot-beam-screen");
        context.runOnClient(client -> client.gui.setScreen(net.mavenmc.essentials.client.beam.LootBeamScreen.items(null)));
        context.waitTicks(5);
        dump(context, "loot-beam-items");
        context.runOnClient(client -> client.gui.setScreen(null));
        world.getServer().runCommand("time set day");
        world.getServer().runCommand("kill @e[tag=te_loot]");
        world.getServer().runOnServer(server -> player(server).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)
                .removeModifier(net.mavenmc.essentials.TrueEssentials.id("test_armor")));
        world.getServer().runOnServer(server -> player(server).getInventory().clearContent());
        context.waitTicks(5);
    }

    /** Package B5: the new bookshelves in a row and a chiseled shelf with an enchanted book under the crosshair. */
    private static void bookshelves(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 0");
        context.waitTicks(5);
        BlockPos chiseled = world.getServer().computeOnServer(server -> {
            ServerPlayer player = player(server);
            BlockPos front = player.blockPosition().offset(0, 1, 3);
            var level = player.level();
            List<Block> shelves = new ArrayList<>(Bookshelves.all());
            shelves.add(Blocks.BOOKSHELF);
            List<Block> chiseledShelves = new ArrayList<>(Bookshelves.chiseled());
            chiseledShelves.add(Blocks.CHISELED_BOOKSHELF);
            for (int i = 0; i < shelves.size(); i++) {
                int x = i < 6 ? i - 6 : i - 5;
                level.setBlockAndUpdate(front.offset(x, 1, 0), shelves.get(i).defaultBlockState());
                level.setBlockAndUpdate(front.offset(x, 0, 0), chiseledShelves.get(i).defaultBlockState()
                        .setValue(ChiseledBookShelfBlock.FACING, Direction.NORTH));
                if (level.getBlockEntity(front.offset(x, 0, 0)) instanceof ChiseledBookShelfBlockEntity other) {
                    other.setItem(i % 6, new ItemStack(Items.BOOK));
                    other.setItem((i + 3) % 6, new ItemStack(Items.BOOK));
                }
            }
            level.setBlockAndUpdate(front, Bookshelves.chiseled().get(0).defaultBlockState()
                    .setValue(ChiseledBookShelfBlock.FACING, Direction.NORTH));
            var shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(front);
            shelf.setItem(0, new ItemStack(Items.BOOK));
            shelf.setItem(1, mendingBook(server));
            shelf.setItem(3, mendingBook(server));
            shelf.setItem(5, new ItemStack(Items.WRITABLE_BOOK));
            return front;
        });
        context.waitTicks(20);
        boolean synced = context.computeOnClient(client -> client.level.getBlockEntity(chiseled) instanceof ChiseledBookShelfBlockEntity shelf
                && shelf.getItem(1).is(Items.ENCHANTED_BOOK));
        check(synced, "the client does not know the books of a chiseled bookshelf");
        dump(context, "bookshelves");
        world.getServer().runCommand("execute as @a at @s run fill ~-7 ~1 ~3 ~7 ~2 ~3 minecraft:air");
        context.waitTicks(5);
    }

    /** Package B4: all 13 poses in a row in front of the player, for the screenshot. */
    private static void armorStandPoses(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ 0 10");
        context.waitTicks(5);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getInventory().clearContent();
            for (int i = 0; i < ArmorStands.POSES.size(); i++) {
                ArmorStand stand = new ArmorStand(player.level(), player.getX() - 6 + i, player.getY(), player.getZ() + 9);
                stand.setYRot(180);
                stand.setYBodyRot(180);
                stand.setYHeadRot(180);
                stand.setShowArms(true);
                stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                ArmorStands.POSES.get(i).apply(stand);
                stand.addTag("te_pose");
                player.level().addFreshEntity(stand);
            }
        });
        context.waitTicks(20);
        dump(context, "armor-stand-poses");
        // The armor stand inventory (owner request 2026-12-12), opened on the stand in the middle.
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            ArmorStand stand = player.level().getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(16)).stream()
                    .filter(s -> ArmorStands.current(s) == 3).findFirst().orElseThrow();
            stand.teleportTo(player.getX(), player.getY(), player.getZ() + 3);
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
            stand.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) ->
                    new net.mavenmc.essentials.building.ArmorStandMenu(id, inventory, stand), stand.getDisplayName()));
        });
        context.waitTicks(10);
        dump(context, "armor-stand-menu");
        world.getServer().runOnServer(server -> player(server).closeContainer());
        context.waitTicks(3);
        // A click on the edge of the base plate hits the block below the stand (boots cover the plate's middle).
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            ArmorStand stand = player.level().getEntitiesOfClass(ArmorStand.class, player.getBoundingBox().inflate(16)).stream()
                    .filter(s -> ArmorStands.current(s) == 3).findFirst().orElseThrow();
            stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            net.minecraft.core.BlockPos below = stand.blockPosition().below();
            net.minecraft.world.phys.Vec3 edge = new net.minecraft.world.phys.Vec3(stand.getX() + 0.3, stand.getY(), stand.getZ() - 0.3);
            player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(edge, net.minecraft.core.Direction.UP, below, false));
            if (!(player.containerMenu instanceof net.mavenmc.essentials.building.ArmorStandMenu)) {
                throw new AssertionError("a click on the base plate edge did not open the armor stand menu");
            }
            player.closeContainer();
        });
        context.waitTicks(3);
        world.getServer().runCommand("kill @e[tag=te_pose]");
        context.waitTicks(5);
    }

    /** Package E5 with real clicks: a shulker box used from the inventory. */
    private static void shulkerBoxes(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            var inventory = player(server).getInventory();
            inventory.clearContent();
            ItemStack box = new ItemStack(Items.SHULKER_BOX);
            box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE, 10))));
            inventory.setItem(9, box);
            inventory.setItem(10, new ItemStack(Items.DIAMOND, 5));
            inventory.setItem(11, new ItemStack(Items.APPLE, 3));
            inventory.setItem(12, new ItemStack(Items.GOLD_INGOT, 4));
            inventory.setItem(13, new ItemStack(Items.IRON_INGOT, 6));
        });
        context.getInput().setCursorPos(2, 2);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitFor(client -> client.gui.screen() instanceof InventoryScreen);
        context.waitTicks(5);
        // In the inventory screen menu slots 9 to 35 are the inventory slots of the same number.

        // Left click with diamonds on the box: they go in.
        clickSlot(context, 10, InputConstants.MOUSE_BUTTON_LEFT);
        clickSlot(context, 9, InputConstants.MOUSE_BUTTON_LEFT);
        check(boxContents(world, 9).equals("[10 minecraft:stone, 5 minecraft:diamond]"), "after putting in: " + boxContents(world, 9));
        check(carried(context).isEmpty() && slotEmpty(world, 10), "the diamonds were not put in");

        // Holding the box and dragging over apples and gold puts both in.
        clickSlot(context, 9, InputConstants.MOUSE_BUTTON_LEFT);
        context.runOnClient(client -> boxDrag((AbstractContainerScreen<?>) client.gui.screen(), 11, 12));
        context.waitTicks(5);
        check(slotEmpty(world, 11) && slotEmpty(world, 12), "dragging the box did not put both stacks in");
        clickSlot(context, 9, InputConstants.MOUSE_BUTTON_LEFT);
        check(boxContents(world, 9).equals("[10 minecraft:stone, 5 minecraft:diamond, 3 minecraft:apple, 4 minecraft:gold_ingot]"),
                "after dragging: " + boxContents(world, 9));

        // Right click with an empty hand takes out the last stack.
        clickSlot(context, 9, InputConstants.MOUSE_BUTTON_RIGHT);
        check(carried(context).equals("4 minecraft:gold_ingot"), "right click took out " + carried(context));
        clickSlot(context, 20, InputConstants.MOUSE_BUTTON_LEFT);

        // The wheel selects another stack, which comes out next; the tooltip shows the grid.
        hoverSlot(context, 9);
        context.getInput().scroll(-1);
        context.waitTicks(3);
        dump(context, "shulker-tooltip");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);
        String selected = carried(context);
        check(!selected.isEmpty() && !selected.contains("apple"), "the wheel did not choose another stack: " + selected);
        clickSlot(context, 21, InputConstants.MOUSE_BUTTON_LEFT);

        // With Ctrl only one item goes in.
        clickSlot(context, 13, InputConstants.MOUSE_BUTTON_LEFT);
        context.runOnClient(client -> controlClick((AbstractContainerScreen<?>) client.gui.screen(), 9));
        context.waitTicks(5);
        check(carried(context).equals("5 minecraft:iron_ingot"), "Ctrl click left " + carried(context) + " on the cursor");
        check(boxContents(world, 9).contains("1 minecraft:iron_ingot"), "Ctrl click put in: " + boxContents(world, 9));
        clickSlot(context, 13, InputConstants.MOUSE_BUTTON_LEFT);
        context.getInput().setCursorPos(2, 2);
        close(context);
    }

    private static void clickSlot(ClientGameTestContext context, int index, int button) {
        hoverSlot(context, index);
        context.getInput().pressMouse(button);
        context.waitTicks(5);
    }

    private static String carried(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            ItemStack stack = client.player.containerMenu.getCarried();
            return stack.isEmpty() ? "" : stack.toString();
        });
    }

    private static boolean slotEmpty(TestSingleplayerContext world, int slot) {
        return world.getServer().computeOnServer(server -> player(server).getInventory().getItem(slot).isEmpty());
    }

    private static String boxContents(TestSingleplayerContext world, int slot) {
        return world.getServer().computeOnServer(server -> player(server).getInventory().getItem(slot)
                .getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                .map(ItemStack::toString).toList().toString());
    }

    private static double[] slotCenter(AbstractContainerScreen<?> screen, int index) {
        var position = (ContainerScreenAccess) screen;
        var slot = screen.getMenu().slots.get(index);
        return new double[] {position.trueEssentials$left() + slot.x + 8, position.trueEssentials$top() + slot.y + 8};
    }

    /** Press on one slot, move to another, release – through Fabric's events, in the order of the game's mouse handler. */
    private static void boxDrag(AbstractContainerScreen<?> screen, int fromSlot, int toSlot) {
        double[] from = slotCenter(screen, fromSlot);
        double[] to = slotCenter(screen, toSlot);
        MouseButtonInfo button = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
        MouseButtonEvent press = new MouseButtonEvent(from[0], from[1], button);
        if (ScreenMouseEvents.allowMouseClick(screen).invoker().allowMouseClick(screen, press)) {
            screen.mouseClicked(press, false);
        }
        MouseButtonEvent moved = new MouseButtonEvent(to[0], to[1], button);
        if (ScreenMouseEvents.allowMouseDrag(screen).invoker().allowMouseDrag(screen, moved, to[0] - from[0], to[1] - from[1])) {
            screen.mouseDragged(moved, to[0] - from[0], to[1] - from[1]);
        }
        if (ScreenMouseEvents.allowMouseRelease(screen).invoker().allowMouseRelease(screen, moved)) {
            screen.mouseReleased(moved);
        }
    }

    /** A left click with Ctrl; the test input of Fabric reports no modifier keys for the mouse. */
    private static void controlClick(AbstractContainerScreen<?> screen, int slot) {
        double[] at = slotCenter(screen, slot);
        MouseButtonInfo button = null;
        for (int bit = 0; bit < 16 && (button == null || !new MouseButtonEvent(at[0], at[1], button).hasControlDownWithQuirk()); bit++) {
            button = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 1 << bit);
        }
        MouseButtonEvent press = new MouseButtonEvent(at[0], at[1], button);
        check(press.hasControlDownWithQuirk(), "no modifier stands for Ctrl");
        if (ScreenMouseEvents.allowMouseClick(screen).invoker().allowMouseClick(screen, press)) {
            screen.mouseClicked(press, false);
        }
        if (ScreenMouseEvents.allowMouseRelease(screen).invoker().allowMouseRelease(screen, press)) {
            screen.mouseReleased(press);
        }
    }

    /** Package E4 with True Backpacks: with a full inventory picked-up items go into the worn backpack. */
    private static void newItemsInBackpack(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getInventory().clearContent();
            for (int slot = 0; slot < 36; slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.BOWL, 64));
            }
            ItemStack backpack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("true_backpacks", "leather_backpack")));
            backpack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.APPLE, 5))));
            BackSlot.inventory(player).setItem(0, backpack);
        });
        context.waitTicks(30);
        check(marked(context).isEmpty(), "stars before picking up into the backpack: " + marked(context));
        // Apples join the apples in the backpack (no new stack), diamonds take the next free backpack slot.
        for (ItemStack stack : List.of(new ItemStack(Items.APPLE, 3), new ItemStack(Items.DIAMOND, 2))) {
            world.getServer().runOnServer(server -> {
                ServerPlayer player = player(server);
                ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack.copy());
                item.setNoPickUpDelay();
                player.level().addFreshEntity(item);
            });
            context.waitTicks(8);
        }
        String backpack = world.getServer().computeOnServer(server -> BackSlot.worn(player(server))
                .get(DataComponents.CONTAINER).nonEmptyItemCopyStream().map(ItemStack::toString).toList().toString());
        check(backpack.contains("8 minecraft:apple") && backpack.contains("2 minecraft:diamond"), "backpack contents: " + backpack);
        int diamonds = NewItemMarks.BACKPACK_START + 1;
        check(marked(context).equals(List.of(diamonds)), "stars after picking up into the backpack: " + marked(context));

        context.getInput().setCursorPos(2, 2);
        context.getInput().pressKey(TrueBackpacksClient.OPEN_KEY);
        context.waitFor(client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
        context.waitTicks(5);
        check(marked(context).equals(List.of(diamonds)), "stars in the open backpack: " + marked(context));
        dump(context, "marks-backpack");
        hoverSlot(context, 1);
        check(marked(context).isEmpty(), "stars after hovering in the backpack: " + marked(context));
        context.getInput().setCursorPos(2, 2);
        close(context);

        // A renamed backpack is sorted with the key too (request of True Backpacks, 2026-12-11).
        world.getServer().runOnServer(server -> {
            ItemStack worn = BackSlot.worn(player(server));
            worn.set(DataComponents.CUSTOM_NAME, Component.literal("Adventure"));
            worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(ItemStack.EMPTY, new ItemStack(Items.STONE, 5),
                    ItemStack.EMPTY, new ItemStack(Items.STONE, 5))));
        });
        context.waitTicks(5);
        context.getInput().pressKey(TrueBackpacksClient.OPEN_KEY);
        context.waitFor(client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
        context.waitTicks(5);
        context.getInput().pressKey(TrueEssentialsClient.SORT_KEY);
        context.waitTicks(10);
        String first = world.getServer().computeOnServer(server -> {
            NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
            BackSlot.worn(player(server)).get(DataComponents.CONTAINER).copyInto(items);
            return items.get(0) + ", " + items.get(1);
        });
        check(first.equals("10 minecraft:stone, 0 minecraft:air"), "renamed backpack after R: " + first);
        close(context);

        // Auto refill takes the next stack from the worn backpack when the inventory has none.
        world.getServer().runOnServer(server -> {
            ServerPlayer player = player(server);
            player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE));
            BackSlot.worn(player).set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.COBBLESTONE, 10))));
        });
        context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
        context.waitTicks(10);
        context.getInput().pressKey(options -> options.keyDrop);
        context.waitTicks(15);
        expectSlot(world, 0, "10 minecraft:cobblestone", "hand refilled from the worn backpack");
        world.getServer().runOnServer(server -> {
            BackSlot.inventory(player(server)).setItem(0, ItemStack.EMPTY);
            player(server).getInventory().clearContent();
        });
        context.waitTicks(5);
    }

    private static List<Integer> marked(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            List<Integer> slots = new ArrayList<>();
            for (int slot = 0; slot < NewItemMarks.SLOTS; slot++) {
                if (NewItemMarks.isMarked(slot)) {
                    slots.add(slot);
                }
            }
            return slots;
        });
    }

    /** Package E3 with real keys. Slot 0 is the hand. */
    private static void autoRefill(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> {
            client.player.getInventory().setSelectedSlot(0);
            client.player.setYRot(0.0F);
            client.player.setXRot(45.0F);
        });
        context.waitTicks(5);

        // Placing the last block; the search starts in the main inventory although the hotbar also has some.
        give(context, world, new ItemStack(Items.STONE), 4, new ItemStack(Items.STONE, 7), 20, new ItemStack(Items.STONE, 30));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(10);
        expectHand(world, "30 minecraft:stone", "placing the last block");
        expectSlot(world, 4, "7 minecraft:stone", "hotbar after placing");

        // Right after using: swapping the hands empties the main hand, but nothing was used up.
        context.getInput().pressKey(options -> options.keySwapOffhand);
        context.waitTicks(10);
        expectHand(world, "0 minecraft:air", "swapping the hands");
        world.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:air");

        // Only the hotbar has more: nothing happens by default, with the setting it is used.
        give(context, world, new ItemStack(Items.DIRT), 4, new ItemStack(Items.DIRT, 7), 20, ItemStack.EMPTY);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(10);
        expectHand(world, "0 minecraft:air", "only the hotbar has more");
        setRefill(context, RefillSettings.DEFAULTS.withRefillFromHotbar(true));
        give(context, world, new ItemStack(Items.DIRT), 4, new ItemStack(Items.DIRT, 7), 20, ItemStack.EMPTY);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(10);
        expectHand(world, "7 minecraft:dirt", "refilling from the hotbar");
        setRefill(context, RefillSettings.DEFAULTS);

        // Eating the last stew: the next one comes, the empty bowl goes onto the other bowls.
        context.runOnClient(client -> client.player.setXRot(-90.0F));
        give(context, world, new ItemStack(Items.MUSHROOM_STEW), 12, new ItemStack(Items.BOWL, 3), 20, new ItemStack(Items.MUSHROOM_STEW));
        world.getServer().runOnServer(server -> player(server).getFoodData().setFoodLevel(6));
        context.waitTicks(5);
        context.getInput().holdKeyFor(options -> options.keyUse, 36);
        context.waitTicks(10);
        expectHand(world, "1 minecraft:mushroom_stew", "eating the last stew");
        expectSlot(world, 12, "4 minecraft:bowl", "bowls after eating");
        expectSlot(world, 20, "0 minecraft:air", "place of the second stew");

        // Emptying the last water bucket: the next one comes; the empty bucket must not call for more empty ones.
        context.runOnClient(client -> client.player.setXRot(45.0F));
        give(context, world, new ItemStack(Items.WATER_BUCKET), 12, new ItemStack(Items.BUCKET, 3), 20, new ItemStack(Items.WATER_BUCKET));
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(30);
        expectHand(world, "1 minecraft:water_bucket", "emptying a bucket");
        expectSlot(world, 12, "4 minecraft:bucket", "empty buckets");
        context.runOnClient(client -> client.player.setXRot(-90.0F));

        // A broken tool; the one with the same enchantments (none) is better than the first one found.
        ItemStack enchanted = world.getServer().computeOnServer(server -> {
            ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
            stack.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 2);
            return stack;
        });
        give(context, world, new ItemStack(Items.IRON_PICKAXE), 12, enchanted, 20, new ItemStack(Items.IRON_PICKAXE));
        breakHand(context, world);
        expectSlot(world, 20, "0 minecraft:air", "place of the plain pickaxe");
        expectHand(world, "1 minecraft:iron_pickaxe", "breaking a pickaxe");
        breakHand(context, world);
        expectHand(world, "1 minecraft:iron_pickaxe", "breaking the second pickaxe");
        expectSlot(world, 12, "0 minecraft:air", "place of the enchanted pickaxe");

        // Dropping: refilled by default, not with the setting off.
        give(context, world, new ItemStack(Items.EGG), 12, new ItemStack(Items.EGG, 5), 20, ItemStack.EMPTY);
        context.getInput().pressKey(options -> options.keyDrop);
        context.waitTicks(5);
        expectHand(world, "5 minecraft:egg", "dropping the last item");
        setRefill(context, RefillSettings.DEFAULTS.withRefillDropped(false));
        give(context, world, new ItemStack(Items.EGG), 12, new ItemStack(Items.EGG, 5), 20, ItemStack.EMPTY);
        context.getInput().pressKey(options -> options.keyDrop);
        context.waitTicks(5);
        expectHand(world, "0 minecraft:air", "dropping with the setting off");
        setRefill(context, RefillSettings.DEFAULTS);

        // Something else takes the item away (command, sheathing a weapon): no refill.
        give(context, world, new ItemStack(Items.IRON_SWORD), 12, new ItemStack(Items.IRON_SWORD), 20, ItemStack.EMPTY);
        world.getServer().runOnServer(server -> player(server).getInventory().setItem(0, ItemStack.EMPTY));
        context.waitTicks(10);
        expectHand(world, "0 minecraft:air", "an item taken away");
    }

    private static void setRefill(ClientGameTestContext context, RefillSettings refill) {
        context.runOnClient(client -> {
            EssentialsConfig config = TrueEssentialsClient.CONFIG.get();
            TrueEssentialsClient.CONFIG.save(new EssentialsConfig(config.inventory(), config.mouse(), refill, config.marker(), config.box(), config.stacks(), config.build(), config.gameplay(), config.beams(), config.beamItems()));
        });
    }

    /** Clears the inventory and fills the hand and two other slots; waits until old use signals are forgotten. */
    private static void give(ClientGameTestContext context, TestSingleplayerContext world, ItemStack hand, int slotA, ItemStack a,
                             int slotB, ItemStack b) {
        // No dropped items that could be picked up, no block from the last step in the way.
        world.getServer().runCommand("kill @e[type=item]");
        world.getServer().runCommand("execute at @p run fill ~-3 ~ ~-3 ~3 ~1 ~3 minecraft:air");
        world.getServer().runOnServer(server -> {
            var inventory = player(server).getInventory();
            inventory.clearContent();
            inventory.setItem(0, hand.copy());
            inventory.setItem(slotA, a.copy());
            inventory.setItem(slotB, b.copy());
        });
        context.waitTicks(30);
    }

    private static void breakHand(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> player(server).getMainHandItem().hurtAndBreak(100_000, player(server), EquipmentSlot.MAINHAND));
        context.waitTicks(10);
    }

    private static void expectHand(TestSingleplayerContext world, String expected, String when) {
        expectSlot(world, 0, expected, "hand after " + when);
    }

    private static void expectSlot(TestSingleplayerContext world, int slot, String expected, String what) {
        String found = world.getServer().computeOnServer(server -> player(server).getInventory().getItem(slot).toString());
        check(found.equals(expected), what + ": " + found + " instead of " + expected);
    }

    /** Package E2 with the real wheel and a drag; works with clicks only, so the server part does not matter. */
    private void mouseFunctions(ClientGameTestContext context, TestSingleplayerContext world) {
        fillInventory(world);
        openChest(context, world, Component.translatable("container.chest"));
        // Wheel down over the 10 stone in the inventory: three single stones go onto the first stone stack of the chest.
        hoverSlot(context, 27 + 22 - 9);
        for (int i = 0; i < 3; i++) {
            context.getInput().scroll(-1);
            context.waitTicks(2);
        }
        context.waitTicks(3);
        check(count(world, false, Items.STONE) == 7 && count(world, true, Items.STONE) == 53, "wheel down did not move three items");
        check(world.getServer().computeOnServer(server -> chest.getItem(8).getCount()) == 28, "the wheel did not fill the unfinished stack");
        // Wheel up fetches one again, from the last stack of the chest.
        context.getInput().scroll(1);
        context.waitTicks(5);
        check(count(world, false, Items.STONE) == 8, "wheel up did not fetch an item");
        check(world.getServer().computeOnServer(server -> chest.getItem(26).getCount()) == 24, "wheel up took from the wrong stack");
        check(context.computeOnClient(client -> client.player.containerMenu.getCarried().isEmpty()), "the wheel left an item on the cursor");

        // Shift and one fast drag across a whole chest row: every stack of the row moves, others stay.
        world.getServer().runOnServer(server -> {
            chest.clearContent();
            for (int i = 0; i < 9; i++) {
                chest.setItem(i, new ItemStack(SORTED.get(i % SORTED.size()), 2));
            }
            chest.setItem(13, new ItemStack(Items.EGG, 2));
        });
        context.waitTicks(5);
        context.runOnClient(client -> shiftDrag((AbstractContainerScreen<?>) client.gui.screen(), 0, 8));
        context.waitTicks(5);
        List<Integer> left = world.getServer().computeOnServer(server -> {
            List<Integer> result = new ArrayList<>();
            for (int i = 0; i < 27; i++) {
                if (!chest.getItem(i).isEmpty()) {
                    result.add(i);
                }
            }
            return result;
        });
        check(left.equals(List.of(13)), "after the Shift-drag these chest slots are filled: " + left);
        close(context);
    }

    /**
     * Press, one movement and release with Shift, in the order of the game's mouse handler. The test input of Fabric
     * reports no modifier keys for the mouse, so the events are made here.
     */
    private static void shiftDrag(AbstractContainerScreen<?> screen, int fromSlot, int toSlot) {
        var position = (ContainerScreenAccess) screen;
        var from = screen.getMenu().slots.get(fromSlot);
        var to = screen.getMenu().slots.get(toSlot);
        double x = position.trueEssentials$left() + from.x + 8;
        double y = position.trueEssentials$top() + from.y + 8;
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        MouseButtonInfo button = null;
        for (int bit = 0; bit < 16 && (button == null || !new MouseButtonEvent(x, y, button).hasShiftDown()); bit++) {
            button = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 1 << bit);
        }
        MouseButtonEvent press = new MouseButtonEvent(x, y, button);
        check(press.hasShiftDown(), "no modifier stands for Shift");
        ScreenMouseEvents.beforeMouseClick(screen).invoker().beforeMouseClick(screen, press);
        screen.mouseClicked(press, false);
        MouseButtonEvent moved = new MouseButtonEvent(x + dx, y + dy, button);
        if (ScreenMouseEvents.allowMouseDrag(screen).invoker().allowMouseDrag(screen, moved, dx, dy)) {
            screen.mouseDragged(moved, dx, dy);
        }
        screen.mouseReleased(moved);
    }

    /** Puts the mouse on a slot of the open menu. */
    private static void hoverSlot(ClientGameTestContext context, int index) {
        double[] point = context.computeOnClient(client -> {
            var screen = (AbstractContainerScreen<?>) client.gui.screen();
            var position = (ContainerScreenAccess) screen;
            var slot = screen.getMenu().slots.get(index);
            double scale = client.getWindow().getGuiScale();
            return new double[] {(position.trueEssentials$left() + slot.x + 8) * scale, (position.trueEssentials$top() + slot.y + 8) * scale};
        });
        context.getInput().setCursorPos(point[0], point[1]);
        context.waitTicks(3);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    /** 10 of each item, stone in two stacks, spread over the chest in the wrong order. */
    private void fillChest() {
        chest.clearContent();
        chest.setItem(3, new ItemStack(Items.DIAMOND, 10));
        chest.setItem(8, new ItemStack(Items.STONE, 25));
        chest.setItem(11, new ItemStack(Items.APPLE, 10));
        chest.setItem(13, new ItemStack(Items.DIRT, 10));
        chest.setItem(20, new ItemStack(Items.OAK_LOG, 10));
        chest.setItem(26, new ItemStack(Items.STONE, 25));
    }

    private static void fillInventory(TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> {
            var inventory = player(server).getInventory();
            inventory.clearContent();
            inventory.setItem(15, new ItemStack(Items.COBBLESTONE, 20));
            inventory.setItem(22, new ItemStack(Items.STONE, 10));
        });
    }

    private void openChest(ClientGameTestContext context, TestSingleplayerContext world, Component title) {
        world.getServer().runOnServer(server -> {
            chest = new SimpleContainer(27);
            fillChest();
            player(server).openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, chest), title));
        });
        context.waitFor(client -> client.gui.screen() instanceof AbstractContainerScreen<?>);
        context.waitTicks(5);
    }

    private static void close(ClientGameTestContext context) {
        context.runOnClient(client -> client.gui.screen().onClose());
        context.waitTicks(5);
    }

    private static void waitForClicks(ClientGameTestContext context) {
        context.waitFor(client -> !ClickRunner.isRunning());
        context.waitTicks(5);
    }

    private void checkSortedChest(TestSingleplayerContext world) {
        List<String> content = world.getServer().computeOnServer(server -> {
            List<String> result = new ArrayList<>();
            for (int i = 0; i < chest.getContainerSize(); i++) {
                if (!chest.getItem(i).isEmpty()) {
                    result.add(i + "=" + chest.getItem(i));
                }
            }
            return result;
        });
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < SORTED.size(); i++) {
            expected.add(i + "=" + new ItemStack(SORTED.get(i), SORTED.get(i) == Items.STONE ? 50 : 10));
        }
        check(content.equals(expected), "chest holds " + content + " instead of " + expected);
    }

    private static void checkInventorySorted(TestSingleplayerContext world) {
        String content = world.getServer().computeOnServer(server ->
                player(server).getInventory().getItem(9) + ", " + player(server).getInventory().getItem(10));
        check(content.contains("stone") && content.contains("cobblestone"), "inventory not sorted: " + content);
    }

    private static void checkInventoryUnsorted(TestSingleplayerContext world, String message) {
        check(world.getServer().computeOnServer(server -> player(server).getInventory().getItem(15).is(Items.COBBLESTONE)), message);
    }

    private int count(TestSingleplayerContext world, boolean inChest, Item item) {
        return world.getServer().computeOnServer(server -> inChest ? chest.countItem(item) : player(server).getInventory().countItem(item));
    }

    private static AbstractWidget find(net.minecraft.client.gui.screens.Screen screen, String key) {
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget.getMessage().getContents() instanceof TranslatableContents contents && contents.getKey().equals(key)) {
                return widget;
            }
        }
        return null;
    }

    private static void hover(ClientGameTestContext context, String key) {
        double[] point = context.computeOnClient(client -> {
            AbstractWidget widget = find(client.gui.screen(), key);
            double scale = client.getWindow().getGuiScale();
            return widget == null ? null : new double[] {(widget.getX() + 5.5) * scale, (widget.getY() + 5.5) * scale};
        });
        check(point != null, "button missing: " + key);
        context.getInput().setCursorPos(point[0], point[1]);
        context.waitTicks(5);
    }

    private static void click(ClientGameTestContext context, String key) {
        hover(context, key);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(5);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Screenshot, also written to the log as base64, so it can be checked without downloading CI artifacts. */
    private static void dump(ClientGameTestContext context, String name) {
        dump(context, name, false);
    }

    /** @param bottom the lower part of the window (hotbar) instead of the middle */
    private static void dump(ClientGameTestContext context, String name, boolean bottom) {
        context.takeScreenshot("essentials-" + name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains("essentials-" + name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
            if (file == null) {
                LOGGER.warn("[shot] {} not found", name);
                return;
            }
            BufferedImage image = ImageIO.read(file.toFile());
            int w = Math.min(image.getWidth(), 900);
            int h = Math.min(image.getHeight(), 520);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image.getSubimage((image.getWidth() - w) / 2, bottom ? image.getHeight() - h : (image.getHeight() - h) / 2, w, h), "png", out);
            String data = Base64.getEncoder().encodeToString(out.toByteArray());
            int parts = (data.length() + 3999) / 4000;
            for (int i = 0; i < parts; i++) {
                LOGGER.info("[shot {} {}/{}] {}", name, i + 1, parts, data.substring(i * 4000, Math.min(data.length(), (i + 1) * 4000)));
            }
        } catch (Exception e) {
            LOGGER.warn("[shot] {} failed: {}", name, e.toString());
        }
    }
}
