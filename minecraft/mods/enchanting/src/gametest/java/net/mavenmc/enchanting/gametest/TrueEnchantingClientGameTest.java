package net.mavenmc.enchanting.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.enchanting.network.Rules;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client with True Enchanting creates a singleplayer world and checks the tooltips
 * (E1): an enchanted book shows the description, a sword shows them only with Shift and
 * otherwise the Shift hint.
 */
public final class TrueEnchantingClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_enchanting/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!FabricLoader.getInstance().isModLoaded("true_enchanting")) {
            throw new AssertionError("true_enchanting is not loaded");
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("true_enchanting-world-entered");

            List<String> book = context.computeOnClient(client -> tooltip(client, true));
            List<String> sword = context.computeOnClient(client -> tooltip(client, false));
            LOGGER.info("[client-gametest] book tooltip: {}", book);
            LOGGER.info("[client-gametest] sword tooltip: {}", sword);

            require(book.stream().anyMatch(line -> line.endsWith("Sharpness III")), "book: plain name", book);
            require(book.stream().anyMatch(line -> line.contains("Increases attack damage.")), "book: description", book);
            require(sword.stream().noneMatch(line -> line.contains("Increases attack damage.")), "sword: no description without Shift", sword);
            require(sword.stream().anyMatch(line -> line.contains("Hold Shift")), "sword: Shift hint", sword);

            // E6: a book with a new enchantment shows its name and short description.
            List<String> frostbite = context.computeOnClient(client -> {
                Holder<Enchantment> holder = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, net.mavenmc.enchanting.TrueEnchanting.id("frostbite")));
                return EnchantmentHelper.createBook(new EnchantmentInstance(holder, 2))
                        .getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
                        .stream().map(Component::getString).toList();
            });
            LOGGER.info("[client-gametest] frostbite book tooltip: {}", frostbite);
            require(frostbite.stream().anyMatch(line -> line.endsWith("Frostbite II")), "new enchantment: name", frostbite);
            require(frostbite.stream().anyMatch(line -> line.contains("Hits freeze and slow the target.")), "new enchantment: description", frostbite);

            // E2: the enchanting table screen with our changes opens and draws (loads the screen mixin).
            context.runOnClient(client -> client.gui.setScreen(new EnchantmentScreen(new EnchantmentMenu(0, client.player.getInventory()),
                    client.player.getInventory(), Component.translatable("container.enchant"))));
            context.waitTicks(5);
            context.takeScreenshot("true_enchanting-table-screen");
            boolean rules = context.computeOnClient(client -> Rules.fromServer() != null && Rules.fromServer().rerollEnabled());
            context.runOnClient(client -> client.gui.setScreen(null));

            // E2b: a table with a kept sword and lapis draws them floating above the book.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos pos = player.blockPosition().relative(player.getDirection(), 2);
                server.overworld().setBlockAndUpdate(pos, Blocks.ENCHANTING_TABLE.defaultBlockState());
                if (server.overworld().getBlockEntity(pos) instanceof TableItemsHolder holder) {
                    holder.trueEnchanting$items().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
                    holder.trueEnchanting$items().setItem(1, new ItemStack(Items.LAPIS_LAZULI, 3));
                }
            });
            context.waitTicks(20);
            context.takeScreenshot("true_enchanting-floating-items");

            // E3: the real enchanting table with a sword: reroll button and level slider (logged for review).
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                BlockPos pos = player.blockPosition().relative(player.getDirection().getClockWise(), 2);
                server.overworld().setBlockAndUpdate(pos, Blocks.ENCHANTING_TABLE.defaultBlockState());
                // Ten bookshelves, so the slider (how many shelves count) is shown.
                int shelves = 0;
                for (BlockPos offset : net.minecraft.world.level.block.EnchantingTableBlock.BOOKSHELF_OFFSETS) {
                    if (shelves++ == 10) {
                        break;
                    }
                    server.overworld().setBlockAndUpdate(pos.offset(offset), Blocks.BOOKSHELF.defaultBlockState());
                }
                player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new EnchantmentMenu(id, inventory,
                        ContainerLevelAccess.create(server.overworld(), pos)), Component.translatable("container.enchant")));
                player.containerMenu.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
                player.containerMenu.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, 10));
            });
            context.waitTicks(10);
            dump(context, "true_enchanting-table-slider", 420, 360);
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().closeContainer());
            context.waitTicks(5);
            // E10 preview: icons and colours in front of enchantment names, shown in the real inventory.
            tooltipShot(context, world, "true_enchanting-e10-vanilla", new String[] {"minecraft:sharpness", "minecraft:fire_aspect",
                    "minecraft:looting", "minecraft:unbreaking", "minecraft:mending", "minecraft:vanishing_curse"}, new int[] {5, 2, 3, 3, 1, 1});
            tooltipShot(context, world, "true_enchanting-e10-ours", new String[] {"true_enchanting:frostshot", "true_enchanting:longshot",
                    "true_enchanting:quickdraw", "minecraft:power", "true_enchanting:fragility_curse"}, new int[] {2, 3, 2, 5, 1});
            if (!rules) {
                throw new AssertionError("the server did not send the enchanting table rules");
            }
        }
        LOGGER.info("[client-gametest] True Enchanting: world entered, enchantment descriptions checked");
    }

    private static List<String> tooltip(Minecraft client, boolean book) {
        Holder<Enchantment> sharpness = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        ItemStack stack;
        if (book) {
            stack = EnchantmentHelper.createBook(new EnchantmentInstance(sharpness, 3));
        } else {
            stack = new ItemStack(Items.DIAMOND_SWORD);
            stack.enchant(sharpness, 3);
        }
        return stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL)
                .stream().map(Component::getString).toList();
    }

    /** Puts a book with these enchantments into the first hotbar slot, opens the inventory and hovers over it. */
    private static void tooltipShot(ClientGameTestContext context, TestSingleplayerContext world, String name, String[] ids, int[] levels) {
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            var lookup = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantmentHelper.updateEnchantments(book, enchantments -> {
                for (int i = 0; i < ids.length; i++) {
                    enchantments.set(lookup.getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,
                            net.minecraft.resources.Identifier.parse(ids[i]))), levels[i]);
                }
            });
            player.getInventory().setItem(0, book);
        });
        context.waitTicks(5);
        context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
        context.waitTicks(5);
        double[] cursor = context.computeOnClient(client -> {
            var window = client.getWindow();
            int left = (window.getGuiScaledWidth() - 176) / 2;
            int top = (window.getGuiScaledHeight() - 166) / 2;
            double scale = window.getGuiScale();
            return new double[] {(left + 8 + 8) * scale, (top + 142 + 8) * scale};
        });
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.waitTicks(5);
        dump(context, name, 4000, 4000);
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(3);
    }

    private static void require(boolean condition, String what, List<String> lines) {
        if (!condition) {
            throw new AssertionError("Tooltip check failed (" + what + "): " + lines);
        }
    }

    /** Screenshot plus its middle part as base64 in the log (same helper as True Accessories' client test). */
    private static void dump(ClientGameTestContext context, String name, int cropWidth, int cropHeight) {
        context.takeScreenshot(name);
        try (Stream<Path> files = Files.list(FabricLoader.getInstance().getGameDir().resolve("screenshots"))) {
            Path file = files.filter(p -> p.getFileName().toString().contains(name))
                    .max(Comparator.comparingLong(p -> p.toFile().lastModified())).orElse(null);
            if (file == null) {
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
