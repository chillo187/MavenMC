package net.mavenmc.enchanting.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: a real client with True Enchanting creates a singleplayer world, renders it and keeps
 * running. Later packages add their checks here (tooltips, enchanting table, grindstone).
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
        }
        LOGGER.info("[client-gametest] True Enchanting: world entered with the mod loaded");
    }
}
