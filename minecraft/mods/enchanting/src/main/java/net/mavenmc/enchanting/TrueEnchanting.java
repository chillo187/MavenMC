package net.mavenmc.enchanting;

import net.fabricmc.api.ModInitializer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.enchanting.config.EnchantingConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of True Enchanting (server and client). Registers the settings; the features follow
 * package by package (docs/specs/TRUE_ENCHANTING.md).
 */
public final class TrueEnchanting implements ModInitializer {
    public static final String MOD_ID = EnchantingConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<EnchantingConfig> config;

    /** The current settings (defaults before the mod is initialised, e.g. in unit tests). */
    public static EnchantingConfig config() {
        return config == null ? EnchantingConfig.DEFAULTS : config.get();
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, EnchantingConfig.SPEC, EnchantingConfig.SETTINGS);
        LOGGER.info("[{}] Common initialization complete.", MOD_ID);
    }
}
