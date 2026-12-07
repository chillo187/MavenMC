package net.mavenmc.backpacks.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.WornBackpackSlot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.mavenmc.backpacks.BackpackTier;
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
 * mouse button; the backpack screen must open with the tier's rows.
 */
public final class TrueBackpacksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_backpacks/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BackpackItems.get(BackpackTier.DIAMOND)));
            });
            context.runOnClient(client -> client.player.setXRot(-90.0F));
            context.waitTicks(5);
            context.takeScreenshot("true_backpacks-holding");

            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            context.takeScreenshot("true_backpacks-open");
            int rows = context.computeOnClient(client -> client.gui.screen() instanceof ContainerScreen screen
                    ? screen.getMenu().getRowCount() : -1);
            if (rows != BackpackTier.DIAMOND.rows()) {
                throw new AssertionError("backpack screen not open after a real right-click (rows " + rows + ")");
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);

            // Wear a backpack and look at it from behind (render placement check).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BackSlot.inventory(player).setItem(0, new ItemStack(BackpackItems.get(BackpackTier.DIAMOND)));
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
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

            // All five tiers as big item displays in front of the player (texture check), two angles.
            BlockPos at = world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
            String[][] rotations = {{"0f,0.985f,0f,-0.174f", "2.6"}, {"0f,0.342f,0f,0.94f", "1.0"}};
            for (String[] rotation : rotations) {
                for (BackpackTier tier : BackpackTier.values()) {
                    double x = at.getX() + 0.5 + (tier.ordinal() - 2) * 1.3;
                    world.getServer().runCommand("summon minecraft:item_display " + x + " " + (at.getY() + Double.parseDouble(rotation[1]))
                            + " " + (at.getZ() + 4.5) + " {item:{id:\"true_backpacks:" + tier.itemId() + "\",count:1},"
                            + "transformation:{left_rotation:[" + rotation[0] + "],right_rotation:[0f,0f,0f,1f],"
                            + "translation:[0f,0f,0f],scale:[1.2f,1.2f,1.2f]}}");
                }
            }
            for (BackpackTier tier : BackpackTier.values()) {
                int x = at.getX() + (tier.ordinal() - 2) * 2;
                world.getServer().runCommand("setblock " + x + " " + at.getY() + " " + (at.getZ() + 3)
                        + " true_backpacks:" + tier.itemId() + "[facing=north]");
            }
            context.runOnClient(client -> {
                client.player.setXRot(0.0F);
                client.player.setYRot(0.0F);
            });
            context.waitTicks(10);
            dump(context, "tiers", 760, 420);
            world.getServer().runCommand("kill @e[type=minecraft:item_display]");
            world.getServer().runCommand("fill " + (at.getX() - 6) + " " + at.getY() + " " + (at.getZ() + 3) + " "
                    + (at.getX() + 6) + " " + at.getY() + " " + (at.getZ() + 3) + " minecraft:air");

            // Place a backpack with a real right-click on the ground, open it, take it back with sneak + right-click.
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst()
                    .setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BackpackItems.get(BackpackTier.BAMBOO))));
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
                    if (level.getBlockState(pos).getBlock() == BackpackBlocks.get(BackpackTier.BAMBOO)) {
                        return pos.immutable();
                    }
                }
                return null;
            });
            if (placedAt == null) {
                throw new AssertionError("real right-click on the ground did not place the backpack");
            }
            dump(context, "placed", 480, 300);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.waitTicks(10);
            int placedRows = context.computeOnClient(client -> client.gui.screen() instanceof ContainerScreen screen
                    ? screen.getMenu().getRowCount() : -1);
            if (placedRows != BackpackTier.BAMBOO.rows()) {
                throw new AssertionError("right-click did not open the placed backpack (rows " + placedRows + ")");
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
                    .getMainHandItem().is(BackpackItems.get(BackpackTier.BAMBOO)));
            if (!inHand) {
                throw new AssertionError("sneak + right-click did not take the placed backpack back into the hand");
            }
            context.runOnClient(client -> client.player.setXRot(0.0F));

            // The survival inventory shows the worn backpack in the side panel.
            context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
            context.waitTicks(10);
            int activePanelSlots = context.computeOnClient(client -> {
                int count = 0;
                for (var slot : client.player.inventoryMenu.slots) {
                    if (slot instanceof WornBackpackSlot && slot.isActive()) {
                        count++;
                    }
                }
                return count;
            });
            dump(context, "inventory-panel", 900, 500);
            if (activePanelSlots != BackpackTier.DIAMOND.slots()) {
                throw new AssertionError("side panel shows " + activePanelSlots + " slots");
            }
            // Fold the panel in with its button (real mouse click) and out again.
            int[] buttonCenter = context.computeOnClient(client -> {
                for (var widget : net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(client.gui.screen())) {
                    if (widget.getMessage().getString().equals(">")) {
                        return new int[] {widget.getX() + widget.getWidth() / 2, widget.getY() + widget.getHeight() / 2};
                    }
                }
                return null;
            });
            if (buttonCenter == null) {
                throw new AssertionError("panel button missing");
            }
            double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
            context.getInput().setCursorPos(buttonCenter[0] * scale, buttonCenter[1] * scale);
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            dump(context, "inventory-panel-folded", 900, 500);
            boolean folded = context.computeOnClient(client -> !net.mavenmc.backpacks.BackpackPanel.visible);
            if (!folded) {
                throw new AssertionError("panel button did not fold the panel in");
            }
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(5);

            // Hovering a backpack shows its contents as a slot grid and "Slot: Back" (owner request 2026-12-07).
            world.getServer().runOnServer(server -> {
                ItemStack shown = new ItemStack(BackpackItems.get(BackpackTier.TURTLE_SHELL));
                net.mavenmc.backpacks.BackpackContainer contents =
                        new net.mavenmc.backpacks.BackpackContainer(shown, BackpackTier.TURTLE_SHELL.slots());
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
            int wornRows = context.computeOnClient(client -> client.gui.screen() instanceof ContainerScreen screen
                    ? screen.getMenu().getRowCount() : -1);
            if (wornRows != BackpackTier.DIAMOND.rows()) {
                throw new AssertionError("key B did not open the worn backpack (rows " + wornRows + ")");
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);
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
