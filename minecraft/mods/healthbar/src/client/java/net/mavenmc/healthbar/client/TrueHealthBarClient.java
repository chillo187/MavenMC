package net.mavenmc.healthbar.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint of True HealthBar (client-only mod). */
public final class TrueHealthBarClient implements ClientModInitializer {
    public static final String MOD_ID = HealthBarConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(MOD_ID, "healthbar"));
    /** Key H opens the quick settings (owner decision 2026-12-07, like the reference's selector on H). */
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.true_healthbar.open", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_H, CATEGORY);

    private static ManagedConfig<HealthBarConfig> config;
    /** Set by the chat command; the screen opens on the next tick, after the chat screen has closed. */
    private static boolean openScreenNextTick;

    /** Current settings. */
    public static HealthBarConfig config() {
        return config == null ? HealthBarConfig.DEFAULTS : config.get();
    }

    public static ManagedConfig<HealthBarConfig> managedConfig() {
        return config;
    }

    /** Opens the quick settings over the current screen. */
    public static void openScreen() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new HealthBarScreen(minecraft.gui.screen()));
    }

    @Override
    public void onInitializeClient() {
        config = ManagedConfig.register(MOD_ID, HealthBarConfig.SPEC, HealthBarConfig.SETTINGS);
        HideHooks.load();
        HealthBarConfig.setScreenOpener(TrueHealthBarClient::openScreen);
        KeyMappingHelper.registerKeyMapping(OPEN_KEY);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                ClientCommands.literal("truehealthbar").executes(context -> {
                    openScreenNextTick = true;
                    return 1;
                })));
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (OPEN_KEY.consumeClick()) {
                if (minecraft.gui.screen() == null) {
                    openScreen();
                }
            }
            if (openScreenNextTick && minecraft.gui.screen() == null) {
                openScreenNextTick = false;
                openScreen();
            }
            long start = FrameTimer.begin();
            EntityTracker.tick(minecraft, config());
            DamageNumbers.tick(minecraft, config());
            MiniBosses.tick(minecraft, config());
            FrameTimer.end(start);
        });
        BossBarRenderer.register();
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> DamageNumbers.submit(context.submitNodeCollector()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            EntityTracker.clear();
            DamageNumbers.clear();
            MiniBosses.clear();
        });
        LOGGER.info("[{}] Initialized.", MOD_ID);
    }
}
