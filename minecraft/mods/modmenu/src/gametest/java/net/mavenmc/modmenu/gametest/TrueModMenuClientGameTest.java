package net.mavenmc.modmenu.gametest;

import java.util.Arrays;
import java.util.List;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.core.settings.ManagedConfig;
import net.minecraft.client.gui.screens.Screen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.modmenu.catalog.ModCatalog;
import net.mavenmc.modmenu.client.TrueModMenuClient;
import net.mavenmc.modmenu.client.screen.ModsScreen;
import net.mavenmc.modmenu.client.settings.SettingsScreens;
import net.mavenmc.core.client.settings.TrueSettingsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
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
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            runWithModMenu(context);
            return;
        }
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

        // Without Mod Menu (ADR-0020): the bundled Mod Menu API lets other mods' settings open in True ModMenu.
        check(FabricLoader.getInstance().isModLoaded("true_modmenuapi"), "the bundled Mod Menu API must be loaded without Mod Menu");
        otherModSettings(context, "without Mod Menu");
        Screen apiScreen = context.computeOnClient(client -> ModMenuApi.createModsScreen(client.gui.screen()));
        check(apiScreen instanceof ModsScreen, "ModMenuApi.createModsScreen must open True ModMenu, opened " + apiScreen);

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

    /**
     * Run with the Mod Menu mod installed (CI: {@code -PwithModMenu}): True ModMenu takes its place (ADR-0020) – own
     * Mods button, none of Mod Menu's buttons, Mod Menu's list replaced by True ModMenu's – and other mods' settings
     * still open in True ModMenu. Mod Menu also opens the True settings of every True mod (True Core's entrypoint).
     */
    private static void runWithModMenu(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        check(!FabricLoader.getInstance().isModLoaded("true_modmenuapi"), "the bundled Mod Menu API must step back for Mod Menu");
        List<String> modMenuWidgets = context.computeOnClient(client -> Screens.getWidgets(client.gui.screen()).stream()
                .map(w -> w.getClass().getName()).filter(n -> n.startsWith("com.terraformersmc.")).toList());
        check(modMenuWidgets.isEmpty(), "Mod Menu's buttons must not be on the title screen: " + modMenuWidgets);
        context.takeScreenshot("true_modmenu-with-modmenu-title-screen");

        context.clickScreenButton("true_modmenu.button.mods");
        context.waitForScreen(ModsScreen.class);
        otherModSettings(context, "with Mod Menu");
        boolean offersModMenu = context.computeOnClient(client -> SettingsScreens.thirdPartyIds().contains("modmenu"));
        check(!offersModMenu, "Mod Menu's own options must not be offered");
        context.runOnClient(client -> client.gui.setScreen(new TitleScreen()));
        context.waitForScreen(TitleScreen.class);

        // Mod Menu's list (key binding, other mods) is replaced by True ModMenu's list.
        context.runOnClient(client -> client.gui.setScreen(ModMenuApi.createModsScreen(client.gui.screen())));
        context.waitTicks(2);
        String shown = context.computeOnClient(client -> client.gui.screen().getClass().getName());
        check(ModsScreen.class.getName().equals(shown), "Mod Menu's list must be replaced by True ModMenu's, shown: " + shown);
        context.takeScreenshot("true_modmenu-with-modmenu-replaced-list");
        context.runOnClient(client -> client.gui.setScreen(new TitleScreen()));
        context.waitForScreen(TitleScreen.class);

        List<String> ids = TrueConfigs.all().stream().map(ManagedConfig::modId).toList();
        check(ids.contains("true_timber") && ids.contains(TrueModMenuClient.MOD_ID), "True configs missing: " + ids);
        for (String id : ids) {
            Screen screen = context.computeOnClient(client -> modMenuConfigScreen(id, client.gui.screen()));
            check(screen instanceof TrueSettingsScreen<?>, "Mod Menu did not open the True settings of " + id + ": " + screen);
        }
        LOGGER.info("[client-gametest] Mod Menu compatibility: True ModMenu replaces Mod Menu, {} True mods also open their settings from Mod Menu ({})", ids.size(), ids);
    }

    /** From the mods screen: the test mod's settings (registered through the Mod Menu API) open and return. */
    private static void otherModSettings(ClientGameTestContext context, String setup) {
        java.util.Set<String> ids = context.computeOnClient(client -> java.util.Set.copyOf(SettingsScreens.thirdPartyIds()));
        check(ids.contains("true_modmenu_gametest"), "the test mod's Mod Menu settings are missing " + setup + ": " + ids);
        LOGGER.info("[client-gametest] Settings of other mods {}: {}", setup, new java.util.TreeSet<>(ids));
        context.runOnClient(client -> ((ModsScreen) client.gui.screen()).selectMod("true_modmenu_gametest"));
        context.clickScreenButton("true_modmenu.settings.open");
        context.waitForScreen(TestModMenuSettings.TestSettingsScreen.class);
        context.takeScreenshot("true_modmenu-other-mod-settings-" + (setup.startsWith("with ") ? "with-modmenu" : "alone"));
        context.clickScreenButton("gui.done");
        context.waitForScreen(ModsScreen.class);

        // The "minecraft" entry opens Minecraft's own options.
        context.runOnClient(client -> ((ModsScreen) client.gui.screen()).selectMod("minecraft"));
        context.clickScreenButton("true_modmenu.settings.open");
        context.waitForScreen(OptionsScreen.class);
        context.clickScreenButton("gui.done");
        context.waitForScreen(ModsScreen.class);
    }

    /** Mod Menu's own lookup (public static API of its main class), called by reflection: no compile dependency. */
    private static Screen modMenuConfigScreen(String modId, Screen parent) {
        try {
            return (Screen) Class.forName("com.terraformersmc.modmenu.ModMenu")
                    .getMethod("getConfigScreen", String.class, Screen.class)
                    .invoke(null, modId, parent);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Mod Menu lookup failed for " + modId, e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
