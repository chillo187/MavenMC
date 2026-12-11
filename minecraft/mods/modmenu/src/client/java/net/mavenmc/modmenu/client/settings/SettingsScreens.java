package net.mavenmc.modmenu.client.settings;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Optional;
import java.util.function.Function;
import net.mavenmc.core.client.settings.TrueSettingsScreen;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.core.settings.TrueConfigs;
import net.mavenmc.modmenu.client.compat.ModMenuOverride;
import net.mavenmc.modmenu.compat.ModMenuApiBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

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

    /** Minecraft's own options open for the "minecraft" entry, like in Mod Menu. */
    private static final String MINECRAFT = "minecraft";

    /** Whether the mod has a settings screen. */
    public static boolean has(String modId) {
        return TrueConfigs.find(modId).isPresent() || thirdParty().containsKey(modId) || MINECRAFT.equals(modId);
    }

    /** Factory for the settings screen of the mod (argument: the screen to return to). */
    public static Optional<Function<Screen, Screen>> find(String modId) {
        Optional<ManagedConfig<?>> own = TrueConfigs.find(modId);
        if (own.isPresent()) {
            return Optional.of(parent -> TrueSettingsScreen.create(parent, own.get()));
        }
        Object factory = thirdParty().get(modId);
        if (factory == null) {
            return MINECRAFT.equals(modId)
                    ? Optional.of(parent -> new OptionsScreen(parent, Minecraft.getInstance().options))
                    : Optional.empty();
        }
        return Optional.of(parent -> bridge.create(factory, parent)
                .filter(Screen.class::isInstance)
                .map(Screen.class::cast)
                .orElse(null));
    }

    /** Ids of the mods whose settings open through the Mod Menu API (for tests and logs). */
    public static Set<String> thirdPartyIds() {
        return thirdParty().keySet();
    }

    /** Third-party factories, loaded on first use (not at game start, to keep startup fast). */
    private static Map<String, Object> thirdParty() {
        if (thirdParty == null) {
            thirdParty = Map.of();
            if (modMenuApiEnabled) {
                ModMenuApiBridge.forInstalledApi().ifPresent(found -> {
                    bridge = found;
                    Map<String, Object> factories = new HashMap<>(found.collect(found.discover()));
                    // True ModMenu takes Mod Menu's place (ADR-0020): Mod Menu's own options (its list and buttons) do not
                    // apply then, and saving them would write the in-memory switches of ModMenuOverride to its file.
                    factories.remove(ModMenuOverride.MOD_MENU_ID);
                    thirdParty = Map.copyOf(factories);
                });
            }
        }
        return thirdParty;
    }
}
