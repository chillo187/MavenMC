package net.mavenmc.core;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entrypoint of true_core, the minimal shared library of all MavenMC mods.
 */
public final class TrueCore implements ModInitializer {
    public static final String MOD_ID = "true_core";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Returns the loaded true_core version, e.g. {@code 0.1.0+mc26.3}. */
    public static String version() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    @Override
    public void onInitialize() {
        LOGGER.info("[{}] Core {} initialized.", MOD_ID, version());
    }
}
