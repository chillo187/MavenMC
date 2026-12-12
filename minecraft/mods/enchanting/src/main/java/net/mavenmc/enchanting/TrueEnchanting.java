package net.mavenmc.enchanting;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of True Enchanting (server and client). Package E0 only sets up the mod; the features
 * follow package by package (docs/specs/TRUE_ENCHANTING.md).
 */
public final class TrueEnchanting implements ModInitializer {
    public static final String MOD_ID = "true_enchanting";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[{}] Common initialization complete.", MOD_ID);
    }
}
