package net.mavenmc.modmenu.client.compat;

import java.lang.reflect.Field;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.mavenmc.modmenu.client.screen.ModsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * When the Mod Menu mod (TerraformersMC, MIT) is installed too, True ModMenu takes its place (owner decision
 * 2026-12-11, ADR-0020):
 * <ul>
 *   <li>Mod Menu's own switches "modify title screen" and "modify game menu" are turned off <b>in memory only</b>
 *       before the title screen or pause menu is built. Mod Menu then leaves both screens untouched (no Mods button,
 *       no shifted buttons), and True ModMenu adds its own buttons as usual. Nothing is written to Mod Menu's config
 *       file, so Mod Menu behaves as before once True ModMenu is removed.</li>
 *   <li>Mod Menu's mod list (opened by its key binding or by another mod through {@code ModMenuApi.createModsScreen})
 *       is replaced by True ModMenu's list right after it opens.</li>
 * </ul>
 * Mod Menu has no public API for this, so its classes are reached by name (checked against Mod Menu 21.0.3 with the
 * api-dump workflow). If that ever fails, its buttons are removed from both screens instead and a warning is logged.
 */
public final class ModMenuOverride {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_modmenu/compat");
    private static final String CONFIG_CLASS = "com.terraformersmc.modmenu.config.ModMenuConfig";
    private static final List<String> SCREEN_SWITCHES = List.of("MODIFY_TITLE_SCREEN", "MODIFY_GAME_MENU");
    /** Mod id of Mod Menu. */
    public static final String MOD_MENU_ID = "modmenu";
    /** Mod Menu's mod list. */
    public static final String MOD_MENU_SCREEN = "com.terraformersmc.modmenu.gui.ModsScreen";
    private static final String MOD_MENU_PACKAGE = "com.terraformersmc.modmenu.";

    private static boolean switchesFailed;

    private ModMenuOverride() {
    }

    public static void register() {
        ScreenEvents.BEFORE_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                turnOffScreenSwitches();
            }
        });
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (MOD_MENU_SCREEN.equals(screen.getClass().getName())) {
                minecraft.gui.setScreen(new ModsScreen(previousScreen(screen)));
            } else if (switchesFailed && (screen instanceof TitleScreen || screen instanceof PauseScreen)) {
                Screens.getWidgets(screen).removeIf(ModMenuOverride::isModMenuWidget);
            }
        });
        LOGGER.info("[true_modmenu] Mod Menu is installed: True ModMenu takes its place (Mods buttons and mod list).");
    }

    /** Whether Mod Menu's buttons are kept off the title screen and pause menu through its own switches. */
    public static boolean screenSwitchesOff() {
        return !switchesFailed;
    }

    private static void turnOffScreenSwitches() {
        if (switchesFailed) {
            return;
        }
        try {
            Class<?> config = Class.forName(CONFIG_CLASS);
            for (String name : SCREEN_SWITCHES) {
                Object option = config.getField(name).get(null);
                option.getClass().getMethod("setValue", boolean.class).invoke(option, false);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            switchesFailed = true;
            LOGGER.warn("Cannot turn off Mod Menu's screen changes; its buttons are removed instead.", e);
        }
    }

    private static boolean isModMenuWidget(AbstractWidget widget) {
        return widget.getClass().getName().startsWith(MOD_MENU_PACKAGE);
    }

    /** The screen Mod Menu's list would return to; falls back to the title screen. */
    private static Screen previousScreen(Screen modMenuScreen) {
        try {
            Field field = modMenuScreen.getClass().getDeclaredField("previousScreen");
            field.setAccessible(true);
            if (field.get(modMenuScreen) instanceof Screen previous) {
                return previous;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.debug("Mod Menu's previous screen not found; returning to the title screen.", e);
        }
        return Minecraft.getInstance().level == null ? new TitleScreen() : null;
    }
}
