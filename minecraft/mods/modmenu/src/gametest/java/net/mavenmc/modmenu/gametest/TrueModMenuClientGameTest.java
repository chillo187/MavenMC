package net.mavenmc.modmenu.gametest;

import java.util.Arrays;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.modmenu.catalog.ModCatalog;
import net.mavenmc.modmenu.client.TrueModMenuClient;
import net.mavenmc.modmenu.client.screen.ModsScreen;
import net.mavenmc.modmenu.client.settings.TrueSettingsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client game test: starts a real Minecraft client (headless in CI), opens the mods screen from the title
 * screen, opens True ModMenu's settings and measures how long opening the mods screen takes.
 */
public final class TrueModMenuClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_modmenu/gametest");
    /** Generous guard for shared CI machines; the target on a mid-range PC is 100 ms with 200 mods. */
    private static final long OPEN_TIME_LIMIT_MS = 500;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        context.takeScreenshot("true_modmenu-title-screen");

        // F1: the Mods button on the title screen opens the mods screen.
        context.clickScreenButton("true_modmenu.button.mods");
        context.waitForScreen(ModsScreen.class);
        context.waitTicks(5);
        context.takeScreenshot("true_modmenu-mods-screen");

        // F10/F11: True ModMenu registered its config and its settings screen opens.
        check(TrueConfigs.find(TrueModMenuClient.MOD_ID).isPresent(), "True ModMenu config is not registered");
        context.runOnClient(client -> ((ModsScreen) client.gui.screen()).selectMod(TrueModMenuClient.MOD_ID));
        context.clickScreenButton("true_modmenu.settings.open");
        context.waitForScreen(TrueSettingsScreen.class);
        context.waitTicks(5);
        context.takeScreenshot("true_modmenu-settings-screen");

        // Done without changes returns to the mods screen and requires no restart.
        context.clickScreenButton("gui.done");
        context.waitForScreen(ModsScreen.class);
        check(!TrueConfigs.anyRestartRequired(), "no restart may be required without changes");

        // Development run includes True Timber: its settings open in the same unified screen.
        check(TrueConfigs.find("true_timber").isPresent(), "True Timber config is not registered in the combined run");
        context.runOnClient(client -> ((ModsScreen) client.gui.screen()).selectMod("true_timber"));
        context.clickScreenButton("true_modmenu.settings.open");
        context.waitForScreen(TrueSettingsScreen.class);
        context.waitTicks(5);
        context.takeScreenshot("true_modmenu-true-timber-settings");
        context.clickScreenButton("gui.done");
        context.waitForScreen(ModsScreen.class);

        // Performance: time to build the mods screen (catalog snapshot + widgets), median of 5.
        int mods = context.computeOnClient(client -> ModCatalog.load().size());
        long[] times = new long[5];
        for (int i = 0; i < times.length; i++) {
            times[i] = context.computeOnClient(client -> {
                long start = System.nanoTime();
                client.gui.setScreen(new ModsScreen(null));
                return (System.nanoTime() - start) / 1_000_000;
            });
            context.waitTick();
        }
        Arrays.sort(times);
        long median = times[times.length / 2];
        LOGGER.info("[benchmark] Mods screen open time with {} mods: median {} ms (all: {})", mods, median, Arrays.toString(times));
        check(median < OPEN_TIME_LIMIT_MS, "opening the mods screen took " + median + " ms");

        context.runOnClient(client -> client.gui.setScreen(new TitleScreen()));
        context.waitForScreen(TitleScreen.class);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
