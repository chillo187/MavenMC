package net.mavenmc.testmod.server;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.mavenmc.testmod.TestMod;

/**
 * Dedicated-server-only entrypoint. Never runs on the client (also not in singleplayer).
 */
public final class TestModServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        TestMod.LOGGER.info("[{}] Dedicated server initialization complete.", TestMod.MOD_ID);
    }
}
