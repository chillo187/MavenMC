package net.mavenmc.perspective.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.perspective.config.PerspectiveConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint of True Perspective (client-only mod). */
public final class TruePerspectiveClient implements ClientModInitializer {
    public static final String MOD_ID = PerspectiveConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "perspective"));
    /** U switches the shoulder (O is the vanilla friends key in 26.3; B, H, R and left Alt belong to other True mods). */
    public static final KeyMapping SIDE_KEY = new KeyMapping("key.true_perspective.side", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_U, CATEGORY);

    private static ManagedConfig<PerspectiveConfig> config;

    /** Current settings. */
    public static PerspectiveConfig config() {
        return config == null ? PerspectiveConfig.DEFAULTS : config.get();
    }

    public static ManagedConfig<PerspectiveConfig> managedConfig() {
        return config;
    }

    @Override
    public void onInitializeClient() {
        config = ManagedConfig.register(MOD_ID, PerspectiveConfig.SPEC, PerspectiveConfig.SETTINGS);
        KeyMappingHelper.registerKeyMapping(SIDE_KEY);
        ClientTickEvents.START_CLIENT_TICK.register(Views::tick);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (SIDE_KEY.consumeClick()) {
                Views.switchSide(minecraft);
            }
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, minecraft) -> minecraft.execute(() -> Views.restore(minecraft)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> Views.remember(minecraft));
        ClientLifecycleEvents.CLIENT_STOPPING.register(Views::remember);
        HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE,
                Identifier.fromNamespaceAndPath(MOD_ID, "view_name"), ViewName::extract);
        LOGGER.info("[{}] Initialized.", MOD_ID);
    }
}
