package net.mavenmc.modmenu.client;

import net.fabricmc.api.ClientModInitializer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.modmenu.client.settings.SettingsScreens;
import net.mavenmc.modmenu.config.ModMenuConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint of True ModMenu.
 */
public final class TrueModMenuClient implements ClientModInitializer {
    public static final String MOD_ID = ModMenuConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<ModMenuConfig> config;

    /** Current settings of True ModMenu. */
    public static ModMenuConfig config() {
        return config == null ? ModMenuConfig.DEFAULTS : config.get();
    }

    @Override
    public void onInitializeClient() {
        config = ManagedConfig.register(MOD_ID, ModMenuConfig.SPEC, ModMenuConfig.SETTINGS);
        SettingsScreens.init(config.get().modMenuApiSupport());
        ModsButtonInjector.register();
        LOGGER.info("[{}] Client initialization complete.", MOD_ID);
    }
}
