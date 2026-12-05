package net.mavenmc.timber;

import net.fabricmc.api.ModInitializer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.timber.command.TimberCommands;
import net.mavenmc.timber.compat.ConflictCheck;
import net.mavenmc.timber.config.TimberConfig;
import net.mavenmc.timber.fell.FallingTrees;
import net.mavenmc.timber.fell.Replanter;
import net.mavenmc.timber.fell.TreeFeller;
import net.mavenmc.timber.network.TimberNetworking;
import net.mavenmc.timber.tree.PlacedLogs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint of True Timber. All gameplay runs on the server (integrated or dedicated). */
public final class TrueTimber implements ModInitializer {
    public static final String MOD_ID = TimberConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<TimberConfig> config;

    /** Current settings (editable in game via the True settings screen). */
    public static TimberConfig config() {
        return config == null ? TimberConfig.DEFAULTS : config.get();
    }

    /** The managed config (for saving changes, e.g. from commands). */
    public static ManagedConfig<TimberConfig> managedConfig() {
        return config;
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, TimberConfig.SPEC, TimberConfig.SETTINGS);
        PlacedLogs.initialize();
        TreeFeller.register();
        FallingTrees.register();
        Replanter.register();
        TimberCommands.register();
        TimberNetworking.initialize();
        ConflictCheck.register();
        config.addListener(updated -> TimberNetworking.sendSettingsToAll());
        LOGGER.info("[{}] Initialized (felling mode {}).", MOD_ID, config.get().fellingMode());
    }
}
