package net.mavenmc.backpacks.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackTier;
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
            LOGGER.info("[client-gametest] True Backpacks: backpack opened with a real right-click");
        }
    }
}
