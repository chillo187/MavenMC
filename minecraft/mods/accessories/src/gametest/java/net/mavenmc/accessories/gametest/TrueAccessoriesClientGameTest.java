package net.mavenmc.accessories.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.accessories.Accessory;
import net.mavenmc.accessories.AccessoryItems;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client enters a world with all accessory slots filled, opens the survival inventory and
 * hovers the armour and offhand slots with the real cursor, so the Trinkets popups show up; screenshots of each
 * popup and of the worn elytra are written into the log (base64) for the placement check.
 */
public final class TrueAccessoriesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_accessories/client_gametest");
    /** Slot positions of the vanilla survival inventory (InventoryMenu), relative to the screen's left/top. */
    /** Points relative to the inventory's left/top: sidebar button at the player preview, hotbar slots 1 and 2. */
    // The ring button right of the recipe book (its middle), then two hotbar items.
    private static final int[][] HOVER = {{net.mavenmc.accessories.client.AccessorySidebar.BUTTON_X + 10, 61 + 9}, {8, 142},
            {26, 142}};
    private static final String[] HOVER_NAMES = {"sidebar-button",
            "tooltip-ring", "tooltip-necklace"};

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                TrueAccessoriesGameTest.slot(player, "head/hat").setItem(0, stack(Accessory.GOLDEN_CIRCLET));
                TrueAccessoriesGameTest.slot(player, "head/face").setItem(0, stack(Accessory.DIVING_GOGGLES));
                TrueAccessoriesGameTest.slot(player, "chest/necklace").setItem(0, stack(Accessory.PANIC_NECKLACE));
                TrueAccessoriesGameTest.slot(player, "chest/elytra").setItem(0, new ItemStack(Items.ELYTRA));
                TrueAccessoriesGameTest.slot(player, "hand/ring").setItem(0, stack(Accessory.DIAMOND_RING));
                TrueAccessoriesGameTest.slot(player, "offhand/ring").setItem(0, stack(Accessory.DIAMOND_RING));
                TrueAccessoriesGameTest.slot(player, "legs/belt").setItem(0, stack(Accessory.LEATHER_BELT));
                TrueAccessoriesGameTest.slot(player, "feet/shoes").setItem(0, stack(Accessory.RUNNING_SHOES));
                player.getInventory().setItem(0, stack(Accessory.DIAMOND_RING));
                player.getInventory().setItem(1, stack(Accessory.PRISMARINE_NECKLACE));
            });
            context.waitTicks(5);

            context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
            context.waitTicks(10);
            dump(context, "inventory", 700, 420);
            double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
            int[] origin = context.computeOnClient(client -> new int[] {
                    (client.gui.screen().width - 176) / 2, (client.gui.screen().height - 166) / 2});
            for (int i = 0; i < HOVER.length; i++) {
                double x = (origin[0] + HOVER[i][0]) * scale;
                double y = (origin[1] + HOVER[i][1]) * scale;
                context.getInput().setCursorPos(x, y);
                context.waitTicks(5);
                dump(context, HOVER_NAMES[i], 700, 420);
                if (i == 0) {
                    // Fold the sidebar out and show the name of an empty slot.
                    context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
                    context.waitTicks(5);
                    if (!context.computeOnClient(client -> net.mavenmc.accessories.client.AccessorySidebar.isOpen())) {
                        throw new AssertionError("the ring button did not open the sidebar");
                    }
                    dump(context, "sidebar-open", 900, 460);
                    int[] empty = context.computeOnClient(client -> {
                        for (net.minecraft.world.inventory.Slot slot : client.player.inventoryMenu.slots) {
                            if (slot.getClass().getName().contains("trinkets") && slot.isActive() && !slot.hasItem()) {
                                return new int[] {slot.x, slot.y};
                            }
                        }
                        return null;
                    });
                    if (empty != null) {
                        context.getInput().setCursorPos((origin[0] + empty[0] + 8) * scale, (origin[1] + empty[1] + 8) * scale);
                        context.waitTicks(5);
                        dump(context, "sidebar-slot-name", 900, 460);
                    } else {
                        LOGGER.warn("[shot] no empty, active Trinkets slot found");
                    }
                }
            }
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);
            // Reopened with the sidebar still open and the mouse away: no "Accessories" tooltip (owner report 2026-12-09).
            context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
            context.getInput().setCursorPos(5, 5);
            context.waitTicks(10);
            dump(context, "reopened", 900, 460);
            context.runOnClient(client -> client.gui.screen().onClose());
            context.waitTicks(5);

            // Ruby blocks in front of the player (ore overlay on vanilla stone/deepslate).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                net.minecraft.core.BlockPos base = player.blockPosition().relative(player.getDirection(), 3).above();
                player.level().setBlockAndUpdate(base.relative(player.getDirection().getCounterClockWise()),
                        net.mavenmc.accessories.RubyBlocks.rubyOre.defaultBlockState());
                player.level().setBlockAndUpdate(base, net.mavenmc.accessories.RubyBlocks.rubyBlock.defaultBlockState());
                player.level().setBlockAndUpdate(base.relative(player.getDirection().getClockWise()),
                        net.mavenmc.accessories.RubyBlocks.deepslateRubyOre.defaultBlockState());
            });
            context.waitTicks(20);
            world.getConnection().waitForChunksRender();
            dump(context, "ruby-blocks", 500, 300);

            // S4: a dormant Mimic and an opened one in front of the player (model and chest texture check).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 2; i++) {
                    net.mavenmc.accessories.mimic.Mimic mimic = net.mavenmc.accessories.mimic.MimicAndCampsites.MIMIC
                            .create(player.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    net.minecraft.core.BlockPos pos = player.blockPosition().relative(player.getDirection(), 2)
                            .relative(i == 0 ? player.getDirection().getCounterClockWise() : player.getDirection().getClockWise(), 1);
                    mimic.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    mimic.setDormant(true);
                    mimic.setFacing(player.getDirection().getOpposite());
                    // Left one rests closed on the ground, right one hangs in the air with its mouth open.
                    if (i == 1) {
                        mimic.setNoGravity(true);
                        mimic.setPos(mimic.getX(), mimic.getY() + 0.6, mimic.getZ());
                    }
                    player.level().addFreshEntity(mimic);
                }
            });
            context.runOnClient(client -> client.player.setXRot(40.0F));
            context.waitTicks(30);
            dump(context, "mimic", 600, 400);
            context.runOnClient(client -> client.player.setXRot(0.0F));

            // The elytra in its slot from behind (worn render check).
            context.runOnClient(client -> {
                client.player.setXRot(10.0F);
                client.player.setYRot(0.0F);
                client.player.setYBodyRot(0.0F);
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(10);
            dump(context, "worn-back", 300, 300);
            // Worn models from the front (owner decision 2026-12-07: Artifacts models), three sets.
            context.runOnClient(client -> {
                client.player.setXRot(0.0F);
                client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(10);
            dump(context, "worn-front-1", 400, 400);
            wear(world, Accessory.DIAMOND_CROWN, Accessory.MINERS_GOGGLES, Accessory.NETHERITE_NECKLACE,
                    Accessory.LEATHER_GLOVES, Accessory.RABBIT_FOOT_SHOES);
            context.waitTicks(10);
            dump(context, "worn-front-2", 400, 400);
            wear(world, Accessory.ANGLERS_HAT, Accessory.COPPER_MONOCLE, Accessory.SHRINKING_CHARM,
                    Accessory.DIGGING_CLAWS, Accessory.STEADFAST_SPIKES);
            context.waitTicks(10);
            dump(context, "worn-front-3", 400, 400);
            wear(world, Accessory.GOLDEN_CIRCLET, Accessory.DIVING_GOGGLES, Accessory.PRISMARINE_NECKLACE,
                    Accessory.IRON_GAUNTLETS, Accessory.FLIPPERS);
            context.waitTicks(10);
            dump(context, "worn-front-4", 400, 400);
            // S2 pieces (owner decision 2026-12-08), belt charm included.
            wear(world, Accessory.COWBOY_HAT, Accessory.MINERS_GOGGLES, Accessory.THORN_PENDANT,
                    Accessory.FIRE_GAUNTLET, Accessory.KITTY_SLIPPERS);
            wearBelt(world, Accessory.OBSIDIAN_SKULL);
            context.waitTicks(10);
            dump(context, "worn-front-5", 400, 400);
            wear(world, Accessory.NOVELTY_DRINKING_HAT, Accessory.DIVING_GOGGLES, Accessory.CHARM_OF_SINKING,
                    Accessory.GOLDEN_HOOK, Accessory.STRIDER_SHOES);
            wearBelt(world, Accessory.UNIVERSAL_ATTRACTOR);
            context.waitTicks(10);
            dump(context, "worn-front-6", 400, 400);
            wear(world, Accessory.PLASTIC_DRINKING_HAT, Accessory.COPPER_MONOCLE, Accessory.PANIC_NECKLACE,
                    Accessory.WITHERED_BRACELET, Accessory.ROOTED_BOOTS);
            wearBelt(world, Accessory.ANTIDOTE_VESSEL);
            context.waitTicks(10);
            dump(context, "worn-front-7", 400, 400);
            // S5 pieces (owner decision 2026-12-09).
            wear(world, Accessory.VAMPIRE_FANGS, Accessory.MINERS_GOGGLES, Accessory.LUCKY_CHARM,
                    Accessory.LEATHER_GLOVES, Accessory.SNOWSHOES);
            context.waitTicks(10);
            dump(context, "worn-front-8", 400, 400);
            wear(world, Accessory.VAMPIRE_FANGS, Accessory.COPPER_MONOCLE, Accessory.CRYSTAL_HEART,
                    Accessory.IRON_GAUNTLETS, Accessory.SNOWSHOES);
            context.waitTicks(10);
            dump(context, "worn-front-9", 400, 400);
            // Close-up of the fangs alone (own model, owner decision 2026-12-09).
            world.getServer().runOnServer(server -> TrueAccessoriesGameTest.slot(
                    server.getPlayerList().getPlayers().getFirst(), "head/face").setItem(0, ItemStack.EMPTY));
            context.runOnClient(client -> client.options.fov().set(30));
            context.waitTicks(10);
            dump(context, "worn-fangs", 300, 300);
            context.runOnClient(client -> client.options.fov().set(70));
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            LOGGER.info("[client-gametest] True Accessories: inventory popups, worn elytra and worn models captured");
        }
    }

    /** Head piece, glasses, necklace, gloves and shoes at once. */
    private static void wear(TestSingleplayerContext world, Accessory head, Accessory face, Accessory necklace,
            Accessory gloves, Accessory shoes) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            TrueAccessoriesGameTest.slot(player, "head/hat").setItem(0, stack(head));
            TrueAccessoriesGameTest.slot(player, "head/face").setItem(0, stack(face));
            TrueAccessoriesGameTest.slot(player, "chest/necklace").setItem(0, stack(necklace));
            TrueAccessoriesGameTest.slot(player, "hand/glove").setItem(0, stack(gloves));
            TrueAccessoriesGameTest.slot(player, "feet/shoes").setItem(0, stack(shoes));
        });
    }

    private static void wearBelt(TestSingleplayerContext world, Accessory belt) {
        world.getServer().runOnServer(server -> TrueAccessoriesGameTest.slot(
                server.getPlayerList().getPlayers().getFirst(), "legs/belt").setItem(0, stack(belt)));
    }

    private static ItemStack stack(Accessory accessory) {
        return new ItemStack(AccessoryItems.get(accessory));
    }

    /**
     * Takes a screenshot and also writes its middle part into the log as base64, so the placement can be checked
     * without downloading CI artifacts (same helper as True Backpacks' client game test).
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
