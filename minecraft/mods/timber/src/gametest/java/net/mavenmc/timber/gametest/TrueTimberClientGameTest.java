package net.mavenmc.timber.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client creates a singleplayer world with True Timber, a tree is built and felled,
 * and the client keeps running (guards against client crashes like the invalid key binding of 2026-12-02).
 */
public final class TrueTimberClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_timber/client_gametest");

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.takeScreenshot("true_timber-world-entered");

            BlockPos base = world.getServer().computeOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                return player.blockPosition().offset(3, 0, 3);
            });
            int x = base.getX();
            int y = base.getY();
            int z = base.getZ();
            world.getServer().runCommand("fill " + (x - 2) + " " + (y + 3) + " " + (z - 2) + " " + (x + 2) + " " + (y + 5) + " " + (z + 2)
                    + " minecraft:oak_leaves[persistent=false]");
            world.getServer().runCommand("fill " + x + " " + y + " " + z + " " + x + " " + (y + 4) + " " + z + " minecraft:oak_log");
            context.waitTicks(10);
            context.takeScreenshot("true_timber-tree-built");

            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                player.gameMode.destroyBlock(base);
            });
            context.waitTicks(20);
            context.takeScreenshot("true_timber-tree-felled");

            int logsLeft = world.getServer().computeOnServer(server -> {
                var level = server.overworld();
                int count = 0;
                for (int dy = 0; dy <= 5; dy++) {
                    if (level.getBlockState(base.above(dy)).is(BlockTags.LOGS)) {
                        count++;
                    }
                }
                return count;
            });
            if (logsLeft != 0) {
                throw new AssertionError(logsLeft + " logs left after felling in a real client world");
            }
            LOGGER.info("[client-gametest] True Timber: world entered, tree felled, client alive");
        }
    }
}
