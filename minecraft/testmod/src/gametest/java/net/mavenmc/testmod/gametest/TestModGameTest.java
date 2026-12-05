package net.mavenmc.testmod.gametest;

import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestHelper;
import net.mavenmc.core.TrueCore;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.testmod.TestMod;
import net.mavenmc.testmod.registry.ModBlocks;

/**
 * Server game tests for true_testmod. They run on a headless dedicated server during {@code build}.
 */
public final class TestModGameTest {
    /** The dedicated server environment is active and both of our mods are loaded. */
    @GameTest
    public void modsLoadOnDedicatedServer(GameTestHelper context) {
        check(FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER,
                "expected a dedicated server environment");
        check(FabricLoader.getInstance().isModLoaded(TrueCore.MOD_ID), "true_core is not loaded");
        check(FabricLoader.getInstance().isModLoaded(TestMod.MOD_ID), "true_testmod is not loaded");
        context.succeed();
    }

    /** The registered test block can be placed in the world. */
    @GameTest
    public void testBlockCanBePlaced(GameTestHelper context) {
        context.setBlock(1, 1, 1, ModBlocks.TEST_BLOCK);
        context.assertBlockPresent(ModBlocks.TEST_BLOCK, 1, 1, 1);
        context.succeed();
    }

    /** The server-side config was loaded and holds a usable welcome message. */
    @GameTest
    public void configIsLoaded(GameTestHelper context) {
        check(TestMod.config() != null, "config was not loaded");
        check(!TestMod.config().welcomeMessage().isEmpty(), "welcome message is empty");
        check(TrueConfigs.find(TestMod.MOD_ID).isPresent(), "config is not registered for the settings screen");
        check(!TrueConfigs.anyRestartRequired(), "a fresh start must not require a restart");
        context.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
