package net.mavenmc.hud.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.mavenmc.hud.api.AmmoSource;
import net.mavenmc.hud.api.HudModuleRegistrar;
import net.mavenmc.hud.api.TrueHudPlugin;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.client.modules.AmmoCounter;
import net.mavenmc.hud.client.modules.ArmorModule;
import net.mavenmc.hud.client.modules.InventoryModule;
import net.mavenmc.hud.client.modules.PotionModule;
import net.mavenmc.hud.client.modules.InspectorModule;
import net.mavenmc.hud.client.modules.PickupModule;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entrypoint of True HUD (client-only mod). */
public final class TrueHudClient implements ClientModInitializer {
    public static final String MOD_ID = HudConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<HudConfig> config;
    private static final HudRenderer RENDERER = new HudRenderer();
    private static final TotemCounter TOTEMS = new TotemCounter();
    /** Set by the chat command; the editor opens on the next tick, after the chat screen has closed. */
    private static boolean openEditorNextTick;

    /** Current settings. */
    public static HudConfig config() {
        return config == null ? HudConfig.DEFAULTS : config.get();
    }

    /** The managed config (for saving changes from the editor and commands). */
    public static ManagedConfig<HudConfig> managedConfig() {
        return config;
    }

    /** Whether the vanilla effect icons are hidden right now. */
    public static boolean hidesVanillaEffects() {
        HudConfig current = config();
        return current.enabled() && current.hideVanillaEffects() && current.visible(HudConfig.POTION);
    }

    /** Modules from other mods (spec E7); a faulty plugin is logged and skipped, never crashes the game. */
    private static void loadPlugins() {
        for (EntrypointContainer<TrueHudPlugin> container
                : FabricLoader.getInstance().getEntrypointContainers(TrueHudPlugin.ENTRYPOINT, TrueHudPlugin.class)) {
            String provider = container.getProvider().getMetadata().getId();
            try {
                container.getEntrypoint().registerModules(new HudModuleRegistrar() {
                    @Override
                    public void register(HudModule module) {
                        String id = module.id();
                        if (!id.startsWith(provider + ":") || id.length() == provider.length() + 1) {
                            LOGGER.error("[{}] Module '{}' from mod '{}' rejected: the id must look like '{}:<name>'.",
                                    MOD_ID, id, provider, provider);
                            return;
                        }
                        if (HudModules.find(id).isPresent()) {
                            LOGGER.error("[{}] Module '{}' from mod '{}' rejected: the id is already used.", MOD_ID, id, provider);
                            return;
                        }
                        HudModules.register(module);
                    }

                    @Override
                    public void registerAmmoSource(AmmoSource source) {
                        AmmoCounter.addSource(provider, source);
                        LOGGER.info("[{}] Ammo source registered by mod '{}'.", MOD_ID, provider);
                    }

                    @Override
                    public void registerInspectorProvider(net.mavenmc.hud.api.InspectorProvider inspectorProvider) {
                        net.mavenmc.hud.client.modules.InspectorProviders.add(provider, inspectorProvider);
                        LOGGER.info("[{}] Inspector provider registered by mod '{}'.", MOD_ID, provider);
                    }
                });
            } catch (RuntimeException | LinkageError e) {
                LOGGER.error("[{}] HUD plugin of mod '{}' failed and was skipped.", MOD_ID, provider, e);
            }
        }
    }

    /** Opens the HUD editor over the current screen (returns to it when closed). */
    public static void openEditor() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new HudEditorScreen(minecraft.gui.screen()));
    }

    public static TotemCounter totemCounter() {
        return TOTEMS;
    }

    public static HudRenderer renderer() {
        return RENDERER;
    }

    @Override
    public void onInitializeClient() {
        config = ManagedConfig.register(MOD_ID, HudConfig.SPEC, HudConfig.SETTINGS);
        HudModules.register(new InventoryModule());
        HudModules.register(new ArmorModule());
        HudModules.register(new PotionModule());
        InspectorModule inspector = new InspectorModule();
        HudModules.register(inspector);
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.hud.network.InspectContentsPayload.TYPE,
                (payload, context) -> inspector.acceptContents(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.hud.network.EntityDataPayload.TYPE,
                (payload, context) -> inspector.acceptEntityData(context.client(), payload));
        ClientPlayNetworking.registerGlobalReceiver(net.mavenmc.hud.network.ExactPickupPayload.TYPE,
                (payload, context) -> PickupModule.onPartialPickup(context.client(), payload.itemEntityId(), payload.amount()));
        HudModules.register(new PickupModule());

        loadPlugins();
        HudConfig.setEditorOpener(TrueHudClient::openEditor);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                ClientCommands.literal("truehud").then(ClientCommands.literal("edit").executes(context -> {
                    openEditorNextTick = true;
                    return 1;
                }))));

        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            if (openEditorNextTick && minecraft.gui.screen() == null) {
                openEditorNextTick = false;
                openEditor();
            }
            if (minecraft.player == null) {
                return;
            }
            for (HudModule module : HudModules.live()) {
                module.tick(minecraft);
            }
            TOTEMS.tick(minecraft);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "modules"), RENDERER);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(MOD_ID, "totem_count"), TOTEMS);
        // Spec H4 / owner decision 5: hide the vanilla effect icons while the Potion HUD shows the same information.
        HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, vanilla -> (graphics, deltaTracker) -> {
            if (!hidesVanillaEffects()) {
                vanilla.extractRenderState(graphics, deltaTracker);
            }
        });
        LOGGER.info("[{}] Initialized ({} HUD modules).", MOD_ID, HudModules.all().size());
    }
}
