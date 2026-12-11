package net.mavenmc.modmenu.client.settings;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.mavenmc.core.client.settings.TrueSettingsScreen;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.modmenu.compat.ModMenuApiBridge;
import net.minecraft.client.gui.screens.Screen;

/**
 * Finds the settings screen of a mod: first the True settings screen (mods that registered a
 * {@link ManagedConfig}), then config screens published through the Mod Menu API (ADR-0010).
 */
public final class SettingsScreens {
    private static boolean modMenuApiEnabled = true;
    private static ModMenuApiBridge bridge;
    private static Map<String, Object> thirdParty;

    private SettingsScreens() {
    }

    /** Called once at client start with the startup value of the "Mod Menu API support" setting. */
    public static void init(boolean enableModMenuApi) {
        modMenuApiEnabled = enableModMenuApi;
    }

    /** Whether the mod has a settings screen. */
    public static boolean has(String modId) {
        return TrueConfigs.find(modId).isPresent() || thirdParty().containsKey(modId);
    }

    /** Factory for the settings screen of the mod (argument: the screen to return to). */
    public static Optional<Function<Screen, Screen>> find(String modId) {
        Optional<ManagedConfig<?>> own = TrueConfigs.find(modId);
        if (own.isPresent()) {
            return Optional.of(parent -> TrueSettingsScreen.create(parent, own.get()));
        }
        Object factory = thirdParty().get(modId);
        if (factory == null) {
            return Optional.empty();
        }
        return Optional.of(parent -> bridge.create(factory, parent)
                .filter(Screen.class::isInstance)
                .map(Screen.class::cast)
                .orElse(null));
    }

    /** Third-party factories, loaded on first use (not at game start, to keep startup fast). */
    private static Map<String, Object> thirdParty() {
        if (thirdParty == null) {
            thirdParty = Map.of();
            if (modMenuApiEnabled) {
                ModMenuApiBridge.forInstalledApi().ifPresent(found -> {
                    bridge = found;
                    thirdParty = Map.copyOf(found.collect(found.discover()));
                });
            }
        }
        return thirdParty;
    }
}
