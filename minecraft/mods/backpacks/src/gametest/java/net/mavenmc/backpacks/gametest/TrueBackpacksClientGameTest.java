package net.mavenmc.backpacks.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.client.BackpackScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.client.TrueBackpacksClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a world, holds a backpack, looks at the sky and right-clicks with the real
 * mouse button; the backpack screen must open with the design's rows.
 */
public final class TrueBackpacksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_backpacks/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BackpackItems.get(BackpackDesign.DIAMOND)));
            });
            context.runOnClient(client -> client.player.setXRot(-90.0F));
            context.waitTicks(5);
            context.takeScreenshot("true_backpacks-holding");

            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof BackpackScreen)) {
                throw new AssertionError("backpack screen not open after a real right-click");
            }
            dump(context, "screen", 900, 520);

            // Hover the next locked slot (cost tooltip), then hold the left mouse button on it to unlock it.
            world.getServer().runCommand("xp add @a 5 levels");
            context.waitTicks(3);
            double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
            int[] lockCenter = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).slotPoint(BackpackSlots.START));
            context.getInput().setCursorPos(lockCenter[0] * scale, lockCenter[1] * scale);
            context.waitTicks(5);
            dump(context, "lock-tooltip", 900, 520);
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(12);
            dump(context, "holding", 900, 520);
            context.waitTicks(18);
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            int unlockedAfterHold = world.getServer().computeOnServer(server ->
                    BackpackSlots.unlocked(server.getPlayerList().getPlayers().getFirst().getMainHandItem()));
            if (unlockedAfterHold != BackpackSlots.START + 1) {
                throw new AssertionError("holding the mouse on the locked slot did not unlock it (" + unlockedAfterHold + ")");
            }
            dump(context, "unlocked", 900, 520);

            // Rename with the pencil (real click, typing, Enter) and sort with the sort button (R2).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                // Through the open menu, like a player moving items.
                player.containerMenu.getSlot(3).set(new ItemStack(net.minecraft.world.item.Items.STONE, 20));
                player.containerMenu.getSlot(6).set(new ItemStack(net.minecraft.world.item.Items.APPLE, 2));
                player.containerMenu.getSlot(8).set(new ItemStack(net.minecraft.world.item.Items.STONE, 20));
            });
            context.waitTicks(5);
            int[] pencil = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).pencilPoint());
            context.getInput().setCursorPos(pencil[0] * scale, pencil[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            context.getInput().typeChars("Abenteuer");
            context.waitTicks(3);
            dump(context, "renaming", 900, 520);
            // Clicking outside the name box confirms the name (Enter does the same).
            context.getInput().setCursorPos(lockCenter[0] * scale, (lockCenter[1] + 40) * scale);
            context.waitTicks(2);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            String renamed = world.getServer().computeOnServer(server ->
                    server.getPlayerList().getPlayers().getFirst().getMainHandItem().getHoverName().getString());
            if (!renamed.equals("Abenteuer")) {
                throw new AssertionError("renaming with the pencil did not work: " + renamed);
            }
            int[] sortButton = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).sortPoint());
            context.getInput().setCursorPos(sortButton[0] * scale, sortButton[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            String first = world.getServer().computeOnServer(server -> new net.mavenmc.backpacks.BackpackContainer(
                    server.getPlayerList().getPlayers().getFirst().getMainHandItem()).getItem(0).toString());
            if (!first.contains("apple")) {
                throw new AssertionError("sort button did not sort: slot 0 = " + first);
            }
            dump(context, "sorted", 900, 520);

            // Module bays (spec section 13): hold the mouse on the locked Magnet bay to unlock it, click it with True
            // Accessories' Universal Magnet on the cursor to install it, take it out with the button beside it.
            world.getServer().runCommand("xp add @a 40 levels");
            context.waitTicks(3);
            int[] bay = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).bayPoint(0));
            context.getInput().setCursorPos(bay[0] * scale, bay[1] * scale);
            context.waitTicks(3);
            dump(context, "bay-locked", 900, 520);
            context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(30);
            context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            boolean bayOpen = world.getServer().computeOnServer(server -> net.mavenmc.backpacks.BackpackModule.unlocked(
                    net.mavenmc.backpacks.BackpackModule.bays(server.getPlayerList().getPlayers().getFirst().getMainHandItem()),
                    net.mavenmc.backpacks.BackpackModule.MAGNET));
            if (!bayOpen) {
                throw new AssertionError("holding the mouse on the Magnet bay did not unlock it");
            }
            dump(context, "bay-empty", 900, 520);
            // True Accessories is only on this test's class path in the combined run; otherwise a stand-in module is put
            // in on the server and the rest (symbol, take-out button) is tested the same way.
            boolean accessories = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("true_accessories");
            LOGGER.info("[client-gametest] True Accessories loaded: {}", accessories);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                // True Accessories renames Universal Attractor to Universal Magnet; the bay accepts both ids.
                ItemStack attractor = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("true_accessories", "universal_magnet")));
                if (attractor.isEmpty()) {
                    attractor = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                            net.minecraft.resources.Identifier.fromNamespaceAndPath("true_accessories", "universal_attractor")));
                }
                if (accessories) {
                    player.containerMenu.setCarried(attractor);
                } else {
                    ((net.mavenmc.backpacks.BackpackMenu) player.containerMenu).moduleSlot(net.mavenmc.backpacks.BackpackModule.MAGNET)
                            .set(new ItemStack(net.minecraft.world.item.Items.COMPASS));
                }
                player.containerMenu.broadcastChanges();
            });
            context.waitTicks(3);
            if (accessories) {
                context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            }
            context.waitTicks(5);
            boolean installed = world.getServer().computeOnServer(server -> net.mavenmc.backpacks.BackpackModule.active(
                    server.getPlayerList().getPlayers().getFirst().getMainHandItem(), net.mavenmc.backpacks.BackpackModule.MAGNET));
            if (!installed) {
                throw new AssertionError("clicking the Magnet bay with the Universal Magnet did not install it");
            }
            context.getInput().setCursorPos(0, 0);
            context.waitTicks(3);
            dump(context, "bay-installed", 900, 520);
            // Drag and drop: clicking the bay picks the module up onto the cursor.
            int[] magnetBay = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).bayPoint(0));
            context.getInput().setCursorPos(magnetBay[0] * scale, magnetBay[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            boolean onCursor = world.getServer().computeOnServer(server -> !server.getPlayerList().getPlayers().getFirst()
                    .containerMenu.getCarried().isEmpty());
            if (!onCursor) {
                throw new AssertionError("clicking the installed module did not pick it up");
            }
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.containerMenu.setCarried(ItemStack.EMPTY);
                // Quiver bay (M2): unlock all bays and put a quiver with arrows in.
                net.mavenmc.backpacks.BackpackModule.setBays(player.getMainHandItem(), 0b111);
                ItemStack quiver = new ItemStack(net.mavenmc.backpacks.Quiver.item());
                net.minecraft.core.NonNullList<ItemStack> arrows = net.minecraft.core.NonNullList.withSize(9, ItemStack.EMPTY);
                arrows.set(0, new ItemStack(net.minecraft.world.item.Items.ARROW, 61));
                arrows.set(1, new ItemStack(net.minecraft.world.item.Items.SPECTRAL_ARROW, 64));
                net.mavenmc.backpacks.Quiver.store(quiver, arrows);
                ((net.mavenmc.backpacks.BackpackMenu) player.containerMenu).moduleSlot(net.mavenmc.backpacks.BackpackModule.QUIVER)
                        .set(quiver);
                player.containerMenu.broadcastChanges();
            });
            context.waitTicks(5);
            int[] quiverBay = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).bayPoint(2));
            context.getInput().setCursorPos(quiverBay[0] * scale, quiverBay[1] * scale);
            context.waitTicks(3);
            dump(context, "bay-quiver-tooltip", 900, 520);
            int[] openButton = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).openPoint(2));
            context.getInput().setCursorPos(openButton[0] * scale, openButton[1] * scale);
            context.waitTicks(3);
            dump(context, "bay-open-button", 900, 520);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof net.mavenmc.backpacks.client.ModuleScreen)) {
                throw new AssertionError("the open button did not open the installed quiver");
            }
            dump(context, "quiver-screen", 900, 520);
            int[] back = context.computeOnClient(client -> ((net.mavenmc.backpacks.client.ModuleScreen) client.gui.screen()).backPoint());
            context.getInput().setCursorPos(back[0] * scale, back[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(10);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof BackpackScreen)) {
                throw new AssertionError("the back arrow did not return to the backpack");
            }
            context.getInput().setCursorPos(0, 0);
            context.waitTicks(3);

            // Customise backpack (R4): open with the brush button, choose the netherite design once unlocked.
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .awardStat(net.minecraft.stats.Stats.ITEM_PICKED_UP.get(net.minecraft.world.item.Items.NETHERITE_INGOT), 1));
            int[] brush = context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).customisePoint());
            context.getInput().setCursorPos(brush[0] * scale, brush[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            if (!context.computeOnClient(client -> ((BackpackScreen) client.gui.screen()).isCustomising())) {
                throw new AssertionError("the brush button did not open Customise backpack");
            }
            int[] netheriteRow = context.computeOnClient(client -> {
                var screen = (BackpackScreen) client.gui.screen();
                return new int[] {net.mavenmc.backpacks.client.CustomiseView.cellX(screen, net.mavenmc.backpacks.BackpackDesign.NETHERITE) + 10,
                        net.mavenmc.backpacks.client.CustomiseView.cellY(screen, net.mavenmc.backpacks.BackpackDesign.NETHERITE) + 10};
            });
            context.getInput().setCursorPos(netheriteRow[0] * scale, netheriteRow[1] * scale);
            context.waitTicks(5);
            dump(context, "customise", 900, 520);
            // Long design names in the preview (shrunk instead of broken inside a word).
            for (BackpackDesign longName : new BackpackDesign[] {BackpackDesign.WANDERING_BAG, BackpackDesign.CARDBOARD_BOX}) {
                int[] cell = context.computeOnClient(client -> {
                    var screen = (BackpackScreen) client.gui.screen();
                    return new int[] {net.mavenmc.backpacks.client.CustomiseView.cellX(screen, longName) + 10,
                            net.mavenmc.backpacks.client.CustomiseView.cellY(screen, longName) + 10};
                });
                context.getInput().setCursorPos(cell[0] * scale, cell[1] * scale);
                context.waitTicks(3);
                dump(context, "preview-" + longName.id().replace('_', '-'), 900, 520);
            }
            context.getInput().setCursorPos(netheriteRow[0] * scale, netheriteRow[1] * scale);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            boolean netherite = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .getMainHandItem().is(BackpackItems.get(net.mavenmc.backpacks.BackpackDesign.NETHERITE)));
            if (!netherite) {
                throw new AssertionError("choosing the netherite design did not change the backpack");
            }
            dump(context, "customised", 900, 520);
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);

            // Wear a backpack and look at it from behind (render placement check).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BackSlot.inventory(player).setItem(0, new ItemStack(BackpackItems.get(BackpackDesign.DIAMOND)));
                player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            });
            context.runOnClient(client -> {
                client.player.setXRot(10.0F);
                client.player.setYRot(0.0F);
                client.player.setYBodyRot(0.0F);
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(10);
            dump(context, "worn-back", 240, 260);
            // Every design worn, from behind and from the side (placement of the Backpacked models, 2026-12-09).
            for (BackpackDesign design : BackpackDesign.values()) {
                world.getServer().runOnServer(server -> BackSlot.inventory(server.getPlayerList().getPlayers().getFirst())
                        .setItem(0, new ItemStack(BackpackItems.get(design))));
                context.runOnClient(client -> {
                    client.player.setYRot(0.0F);
                    client.player.setYBodyRot(0.0F);
                });
                context.waitTicks(4);
                dump(context, "worn-" + design.id().replace('_', '-'), 200, 240);
            }
            // End Crystal worn: two moments of the animation (spinning frame, bobbing crystal).
            world.getServer().runOnServer(server -> BackSlot.inventory(server.getPlayerList().getPlayers().getFirst())
                    .setItem(0, new ItemStack(BackpackItems.get(BackpackDesign.END_CRYSTAL))));
            context.runOnClient(client -> {
                client.player.setYRot(0.0F);
                client.player.setYBodyRot(0.0F);
            });
            context.waitTicks(3);
            dump(context, "crystal-a", 200, 240);
            context.waitTicks(13);
            dump(context, "crystal-b", 200, 240);

            // Exact side view: the third-person camera stays behind (view yaw 0) while head and body are turned by 90
            // degrees. Client game tests only tick on waitTicks, so the pose holds for the screenshot.
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            for (BackpackDesign design : BackpackDesign.values()) {
                world.getServer().runOnServer(server -> BackSlot.inventory(server.getPlayerList().getPlayers().getFirst())
                        .setItem(0, new ItemStack(BackpackItems.get(design))));
                context.waitTicks(3);
                context.runOnClient(client -> {
                    client.player.setYRot(0.0F);
                    client.player.yRotO = 0.0F;
                    client.player.setXRot(0.0F);
                    client.player.xRotO = 0.0F;
                    client.player.setYHeadRot(90.0F);
                    client.player.yHeadRotO = 90.0F;
                    client.player.setYBodyRot(90.0F);
                    client.player.yBodyRotO = 90.0F;
                });
                dump(context, "profile-" + design.id().replace('_', '-'), 200, 240);
            }
            // M4 previews: worn quiver (empty, a third, full) and tool belt with two tools, from behind, the side and the
            // front.
            int[] fills = {0, 200, 576};
            for (int fill : fills) {
                world.getServer().runOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    ItemStack quiver = new ItemStack(net.mavenmc.backpacks.Quiver.item());
                    net.mavenmc.backpacks.ModuleItem.insert(quiver, new ItemStack(net.minecraft.world.item.Items.ARROW, fill));
                    BackSlot.inventory(player).setItem(0, quiver);
                    ItemStack belt = new ItemStack(net.mavenmc.backpacks.ToolBelt.item());
                    net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
                    net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
                    net.mavenmc.backpacks.BeltSlot.inventory(player).setItem(0, belt);
                });
                for (int view = 0; view < 3; view++) {
                    float yaw = view == 0 ? 0.0F : view == 1 ? 90.0F : 180.0F;
                    context.waitTicks(3);
                    context.runOnClient(client -> {
                        client.player.setYRot(0.0F);
                        client.player.yRotO = 0.0F;
                        client.player.setXRot(0.0F);
                        client.player.xRotO = 0.0F;
                        client.player.setYHeadRot(yaw);
                        client.player.yHeadRotO = yaw;
                        client.player.setYBodyRot(yaw);
                        client.player.yBodyRotO = yaw;
                    });
                    dump(context, "module-" + fill + "-" + (view == 0 ? "back" : view == 1 ? "side" : "front"), 200, 240);
                }
            }
            // Quiver and tool belt installed in backpacks (two designs), from behind, the side and the front.
            for (BackpackDesign design : new BackpackDesign[] {BackpackDesign.LEATHER, BackpackDesign.TURTLE_SHELL}) {
                world.getServer().runOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    ItemStack backpack = new ItemStack(BackpackItems.get(design));
                    net.mavenmc.backpacks.BackpackModule.setBays(backpack, 0b111);
                    ItemStack quiver = new ItemStack(net.mavenmc.backpacks.Quiver.item());
                    net.mavenmc.backpacks.ModuleItem.insert(quiver, new ItemStack(net.minecraft.world.item.Items.ARROW, 400));
                    net.mavenmc.backpacks.BackpackModule.install(backpack, net.mavenmc.backpacks.BackpackModule.QUIVER, quiver);
                    ItemStack belt = new ItemStack(net.mavenmc.backpacks.ToolBelt.item());
                    net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
                    net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
                    net.mavenmc.backpacks.BackpackModule.install(backpack, net.mavenmc.backpacks.BackpackModule.TOOL_BELT, belt);
                    BackSlot.inventory(player).setItem(0, backpack);
                    net.mavenmc.backpacks.BeltSlot.inventory(player).setItem(0, ItemStack.EMPTY);
                });
                for (int view = 0; view < 3; view++) {
                    float yaw = view == 0 ? 0.0F : view == 1 ? 90.0F : 180.0F;
                    context.waitTicks(3);
                    context.runOnClient(client -> {
                        client.player.setYRot(0.0F);
                        client.player.yRotO = 0.0F;
                        client.player.setXRot(0.0F);
                        client.player.xRotO = 0.0F;
                        client.player.setYHeadRot(yaw);
                        client.player.yHeadRotO = yaw;
                        client.player.setYBodyRot(yaw);
                        client.player.yBodyRotO = yaw;
                    });
                    dump(context, "installed-" + design.id().replace('_', '-') + "-" + (view == 0 ? "back" : view == 1 ? "side" : "front"), 200, 240);
                }
            }
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BackSlot.inventory(player).setItem(0, new ItemStack(BackpackItems.get(BackpackDesign.NETHERITE)));
                net.mavenmc.backpacks.BeltSlot.inventory(player).setItem(0, ItemStack.EMPTY);
            });
            context.runOnClient(client -> {
                client.player.setYHeadRot(0.0F);
                client.player.setYBodyRot(0.0F);
                client.options.setCameraType(CameraType.FIRST_PERSON);
            });
            context.waitTicks(2);

            // All five tiers as big item displays in front of the player (texture check), two angles.
            BlockPos at = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
            // Items in a 5 x 3 grid (three-quarter view), then the placed blocks in two rows.
            for (BackpackDesign design : BackpackDesign.values()) {
                double x = at.getX() + 0.5 + (design.ordinal() % 5 - 2) * 1.25;
                double y = at.getY() + 3.1 - design.ordinal() / 5 * 1.05;
                world.getServer().runCommand("summon minecraft:item_display " + x + " " + y
                        + " " + (at.getZ() + 4.5) + " {item:{id:\"true_backpacks:" + design.itemId() + "\",count:1},"
                        + "transformation:{left_rotation:[0f,0.985f,0f,-0.174f],right_rotation:[0f,0f,0f,1f],"
                        + "translation:[0f,0f,0f],scale:[1.1f,1.1f,1.1f]}}");
            }
            context.runOnClient(client -> {
                client.player.setXRot(0.0F);
                client.player.setYRot(0.0F);
            });
            context.waitTicks(10);
            dump(context, "designs", 760, 440);
            world.getServer().runCommand("kill @e[type=minecraft:item_display]");
            for (BackpackDesign design : BackpackDesign.values()) {
                int row = design.ordinal() / 8;
                int x = at.getX() + design.ordinal() % 8 - 4 + row;
                world.getServer().runCommand("setblock " + x + " " + at.getY() + " " + (at.getZ() + 4 + row * 2)
                        + " true_backpacks:" + design.itemId() + "[facing=north]");
            }
            context.runOnClient(client -> {
                client.player.setXRot(25.0F);
                client.player.setYRot(0.0F);
            });
            context.waitTicks(10);
            dump(context, "placed-all", 900, 440);
            // A placed backpack with an installed tool belt shows its first two tools at the sides (owner 2026-12-11).
            world.getServer().runOnServer(server -> {
                var level = server.overworld();
                BlockPos pos = at.offset(-5, 1, 4);
                level.setBlockAndUpdate(pos, net.mavenmc.backpacks.BackpackBlocks.get(BackpackDesign.LEATHER).defaultBlockState());
                ItemStack backpack = new ItemStack(BackpackItems.get(BackpackDesign.LEATHER));
                net.mavenmc.backpacks.BackpackModule.setBays(backpack, 0b111);
                ItemStack belt = new ItemStack(net.mavenmc.backpacks.ToolBelt.item());
                net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
                net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
                net.mavenmc.backpacks.BackpackModule.install(backpack, net.mavenmc.backpacks.BackpackModule.TOOL_BELT, belt);
                if (level.getBlockEntity(pos) instanceof net.mavenmc.backpacks.BackpackBlockEntity entity) {
                    entity.fromItem(backpack);
                    entity.modulesChanged();
                }
            });
            context.waitTicks(10);
            dump(context, "placed-tools", 900, 440);
            world.getServer().runCommand("fill " + (at.getX() - 6) + " " + at.getY() + " " + (at.getZ() + 3) + " "
                    + (at.getX() + 6) + " " + at.getY() + " " + (at.getZ() + 7) + " minecraft:air");

            // Place a backpack with a real right-click on the ground, open it, take it back with sneak + right-click.
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BackpackItems.get(BackpackDesign.BAMBOO))));
            context.runOnClient(client -> {
                client.player.setYRot(0.0F);
                client.player.setXRot(55.0F);
            });
            context.waitTicks(5);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            BlockPos placedAt = world.getServer().computeOnServer(server -> {
                var level = server.overworld();
                for (BlockPos pos : BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 2, 3))) {
                    if (level.getBlockState(pos).getBlock() == BackpackBlocks.get(BackpackDesign.BAMBOO)) {
                        return pos.immutable();
                    }
                }
                return null;
            });
            if (placedAt == null) {
                throw new AssertionError("real right-click on the ground did not place the backpack");
            }
            dump(context, "placed", 480, 300);
            // Name tag above the placed backpack while looking at it (owner decision 2026-12-09).
            world.getServer().runOnServer(server -> {
                if (server.overworld().getBlockEntity(placedAt) instanceof net.mavenmc.backpacks.BackpackBlockEntity placed) {
                    placed.setName(net.minecraft.network.chat.Component.literal("Lager"));
                }
            });
            context.waitTicks(10);
            boolean nameSynced = context.computeOnClient(client -> client.level.getBlockEntity(placedAt)
                    instanceof net.mavenmc.backpacks.BackpackBlockEntity placed && placed.customName() != null
                    && placed.customName().getString().equals("Lager"));
            if (!nameSynced) {
                throw new AssertionError("the name of the placed backpack did not reach the client");
            }
            // Step back so the name tag above the backpack is in view, still aiming at the backpack.
            double[] standing = context.computeOnClient(client -> new double[] {client.player.getX(), client.player.getY(),
                    client.player.getZ(), client.player.getYRot(), client.player.getXRot()});
            world.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @a %.2f %d %.2f 0 22",
                    placedAt.getX() + 0.5, placedAt.getY(), placedAt.getZ() - 2.5));
            context.waitTicks(10);
            dump(context, "nametag", 480, 300);
            world.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @a %.3f %.3f %.3f %.1f %.1f",
                    standing[0], standing[1], standing[2], standing[3], standing[4]));
            context.waitTicks(10);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof BackpackScreen)) {
                throw new AssertionError("right-click did not open the placed backpack");
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);
            KeyMapping shift = context.computeOnClient(client -> client.options.keyShift);
            context.getInput().holdKey(shift);
            context.waitTicks(3);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.getInput().releaseKey(shift);
            boolean inHand = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .getMainHandItem().is(BackpackItems.get(BackpackDesign.BAMBOO)));
            if (!inHand) {
                throw new AssertionError("sneak + right-click did not take the placed backpack back into the hand");
            }
            context.runOnClient(client -> client.player.setXRot(0.0F));

            // Unlocking a design shows a toast like a vanilla advancement (owner request 2026-12-09).
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().awardStat(
                    net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.AVIATE_ONE_CM), 100_000));
            context.waitTicks(30);
            dump(context, "toast", 2000, 2000);

            // No side panel any more (rework 2.0): the inventory screen has no backpack slots.
            context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
            context.waitTicks(10);
            int inventorySlots = context.computeOnClient(client -> client.player.inventoryMenu.slots.size());
            dump(context, "inventory", 900, 500);
            LOGGER.info("[client-gametest] inventory menu has {} slots", inventorySlots);

            // Hovering a backpack shows its contents as a slot grid and "Slot: Back" (owner request 2026-12-07).
            world.getServer().runOnServer(server -> {
                ItemStack shown = new ItemStack(BackpackItems.get(BackpackDesign.TURTLE_SHELL));
                net.mavenmc.backpacks.BackpackContainer contents =
                        new net.mavenmc.backpacks.BackpackContainer(shown);
                shown.set(BackpackSlots.Components.UNLOCKED, 20);
                contents.setItem(0, new ItemStack(net.minecraft.world.item.Items.ARROW, 48));
                contents.setItem(4, new ItemStack(net.minecraft.world.item.Items.DIAMOND, 7));
                contents.setItem(13, new ItemStack(net.minecraft.world.item.Items.OAK_LOG, 64));
                server.getPlayerList().getPlayers().getFirst().getInventory().setItem(9, shown);
            });
            context.waitTicks(5);
            int[] slotCenter = context.computeOnClient(client -> {
                var screen = (net.mavenmc.backpacks.client.mixin.AbstractContainerScreenAccessor) client.gui.screen();
                for (var slot : client.player.inventoryMenu.slots) {
                    if (slot.container == client.player.getInventory() && slot.getContainerSlot() == 9) {
                        return new int[] {screen.trueBackpacks$leftPos() + slot.x + 8, screen.trueBackpacks$topPos() + slot.y + 8};
                    }
                }
                return null;
            });
            context.getInput().setCursorPos(slotCenter[0] * scale, slotCenter[1] * scale);
            context.waitTicks(5);
            dump(context, "tooltip", 900, 500);
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);

            // Key B opens the worn backpack.
            context.getInput().pressKey(TrueBackpacksClient.OPEN_KEY);
            context.waitTicks(10);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof BackpackScreen)) {
                throw new AssertionError("key B did not open the worn backpack");
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);
            // Quiver wheel: hold C, point at a segment, let go – that arrow type is chosen. Segments are grouped by type
            // (arrows, spectral, tipped), so segment 1 (40 degrees clockwise from the top) is the spectral arrows in slot 2.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ItemStack quiver = new ItemStack(net.mavenmc.backpacks.Quiver.item());
                net.minecraft.core.NonNullList<ItemStack> arrows = net.minecraft.core.NonNullList.withSize(9, ItemStack.EMPTY);
                arrows.set(0, new ItemStack(net.minecraft.world.item.Items.ARROW, 32));
                arrows.set(2, new ItemStack(net.minecraft.world.item.Items.SPECTRAL_ARROW, 12));
                arrows.set(5, new ItemStack(net.minecraft.world.item.Items.TIPPED_ARROW, 5));
                net.mavenmc.backpacks.Quiver.store(quiver, arrows);
                BackSlot.inventory(player).setItem(0, quiver);
            });
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(5);
            context.getInput().holdKey(options -> TrueBackpacksClient.WHEEL_KEY);
            context.waitTicks(5);
            if (!context.computeOnClient(client -> client.gui.screen() instanceof net.mavenmc.backpacks.client.WheelScreen)) {
                throw new AssertionError("holding C did not open the quiver wheel");
            }
            int[] towardsSlot2 = context.computeOnClient(client -> new int[] {
                    client.gui.screen().width / 2 + (int) Math.round(Math.cos(Math.toRadians(-50)) * 43),
                    client.gui.screen().height / 2 + (int) Math.round(Math.sin(Math.toRadians(-50)) * 43)});
            context.getInput().setCursorPos(towardsSlot2[0] * scale, towardsSlot2[1] * scale);
            context.waitTicks(3);
            dump(context, "quiver-wheel", 900, 520);
            context.getInput().releaseKey(options -> TrueBackpacksClient.WHEEL_KEY);
            context.waitTicks(5);
            int chosen = world.getServer().computeOnServer(server -> net.mavenmc.backpacks.Quiver.selected(
                    BackSlot.worn(server.getPlayerList().getPlayers().getFirst())));
            if (chosen != 2 || context.computeOnClient(client -> client.gui.screen() != null)) {
                throw new AssertionError("letting go of C did not choose quiver slot 2 (chosen " + chosen + ")");
            }

            // Tool wheel (M3): belt worn, hold C, scroll to the tool wheel, point at slot 1, let go – the tool is in hand.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ItemStack belt = new ItemStack(net.mavenmc.backpacks.ToolBelt.item());
                net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
                net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.IRON_AXE));
                net.mavenmc.backpacks.ModuleItem.insert(belt, new ItemStack(net.minecraft.world.item.Items.SHEARS));
                net.mavenmc.backpacks.BeltSlot.inventory(player).setItem(0, belt);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            context.waitTicks(5);
            context.getInput().holdKey(options -> TrueBackpacksClient.WHEEL_KEY);
            context.waitTicks(5);
            context.getInput().scroll(-1);
            context.waitTicks(3);
            int[] towardsSlot1 = context.computeOnClient(client -> new int[] {
                    client.gui.screen().width / 2, client.gui.screen().height / 2 - 46});
            context.getInput().setCursorPos(towardsSlot1[0] * scale, towardsSlot1[1] * scale);
            context.waitTicks(3);
            dump(context, "tool-wheel", 900, 520);
            context.getInput().releaseKey(options -> TrueBackpacksClient.WHEEL_KEY);
            context.waitTicks(5);
            boolean pickaxe = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .getMainHandItem().is(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
            if (!pickaxe) {
                throw new AssertionError("the tool wheel did not put the pickaxe into the hand");
            }
            LOGGER.info("[client-gametest] True Backpacks: opened by right-click and key B, placed, opened and picked up again");
        }
    }

    /**
     * Takes a screenshot and also writes its middle part into the log as base64, so the worn model can be checked
     * without downloading CI artifacts.
     */
    private static void dump(ClientGameTestContext context, String name, int cropWidth, int cropHeight) {
        context.takeScreenshot(name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains(name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
            if (file == null) {
                LOGGER.warn("[shot] {} not found", name);
                return;
            }
            BufferedImage image = ImageIO.read(file.toFile());
            int w = Math.min(image.getWidth(), cropWidth);
            int h = Math.min(image.getHeight(), cropHeight);
            BufferedImage crop = image.getSubimage((image.getWidth() - w) / 2, (image.getHeight() - h) / 2, w, h);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(crop, "png", out);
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
