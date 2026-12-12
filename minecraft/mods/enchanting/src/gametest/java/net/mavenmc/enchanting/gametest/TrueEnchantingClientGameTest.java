package net.mavenmc.enchanting.gametest;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.enchanting.client.table.TableRules;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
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

            require(book.stream().anyMatch(line -> line.equals("Sharpness III")), "book: plain name", book);
            require(book.stream().anyMatch(line -> line.contains("Increases attack damage.")), "book: description", book);
            require(sword.stream().noneMatch(line -> line.contains("Increases attack damage.")), "sword: no description without Shift", sword);
            require(sword.stream().anyMatch(line -> line.contains("Hold Shift")), "sword: Shift hint", sword);

            // E2: the enchanting table screen with our changes opens and draws (loads the screen mixin).
            context.runOnClient(client -> client.gui.setScreen(new EnchantmentScreen(new EnchantmentMenu(0, client.player.getInventory()),
                    client.player.getInventory(), Component.translatable("container.enchant"))));
            context.waitTicks(5);
            context.takeScreenshot("true_enchanting-table-screen");
            boolean rules = context.computeOnClient(client -> TableRules.get() != null && TableRules.get().enabled());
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

    private static void require(boolean condition, String what, List<String> lines) {
        if (!condition) {
            throw new AssertionError("Tooltip check failed (" + what + "): " + lines);
        }
    }
}
