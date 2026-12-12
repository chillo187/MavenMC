package net.mavenmc.enchanting.client;

import net.fabricmc.api.ClientModInitializer;
import net.mavenmc.enchanting.TrueEnchanting;

/** Client entrypoint of True Enchanting. Package E0 only sets up the mod. */
public final class TrueEnchantingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TrueEnchanting.LOGGER.info("[{}] Client initialization complete.", TrueEnchanting.MOD_ID);
    }
}
