package net.mavenmc.portals;

import net.fabricmc.api.ModInitializer;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.design.PortalDesigner;
import net.mavenmc.portals.editor.PortalEditor;
import net.mavenmc.portals.label.PortalLabels;
import net.mavenmc.portals.link.PortalRouter;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.type.PortalTypes;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint of True Portals. All portal logic runs on the server (integrated or dedicated). */
public final class TruePortals implements ModInitializer {
    public static final String MOD_ID = PortalsConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<PortalsConfig> config;

    /** Current settings (editable in game via the True settings screen). */
    public static PortalsConfig config() {
        return config == null ? PortalsConfig.DEFAULTS : config.get();
    }

    /** The managed config (for saving changes, e.g. from game tests). */
    public static ManagedConfig<PortalsConfig> managedConfig() {
        return config;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, PortalsConfig.SPEC, PortalsConfig.SETTINGS);
        PortalRouter.register();
        LyingPortals.register();
        PortalTypes.register();
        PortalColors.register();
        PortalEditor.register();
        PortalLabels.register();
        PortalDesigner.register();
        net.mavenmc.portals.style.PortalStyles.register();
        net.mavenmc.portals.view.ViewLinks.register();
        net.mavenmc.portals.view.Seamless.register();
        LOGGER.info("[{}] Initialized (smart return {}, fixed links {}, piglin spawning {}).", MOD_ID,
                onOff(config.get().smartReturn()), onOff(config.get().fixedLinks()), onOff(config.get().piglinSpawning()));
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
    }
}
