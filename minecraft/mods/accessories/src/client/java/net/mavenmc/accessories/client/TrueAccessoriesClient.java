package net.mavenmc.accessories.client;

import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.accessories.client.render.WornAccessoryModels;
import eu.pb4.trinkets.impl.TrinketsConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

/**
 * Client side of True Accessories: the accessory slots as a fold-out sidebar and the Artifacts-style tooltip.
 */
public final class TrueAccessoriesClient implements ClientModInitializer {
    /** Trinkets Updated layout: a button at the player preview folds out a column with all slots. */
    static final String UI_STYLE = "flat_sidebar";
    /** Slots per column before Trinkets starts a second one: all accessory slots fit in one column. */
    static final int SIDEBAR_HEIGHT = 16;

    private static ManagedConfig<AccessoriesClientConfig> config;

    /** Current client settings (True settings screen). */
    public static AccessoriesClientConfig config() {
        return config == null ? AccessoriesClientConfig.DEFAULTS : config.get();
    }

    @Override
    public void onInitializeClient() {
        config = ManagedConfig.register(AccessoriesClientConfig.MOD_ID, AccessoriesClientConfig.SPEC, AccessoriesClientConfig.SETTINGS);
        WornAccessoryModels.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> useSidebarLayout());
        ItemTooltipCallback.EVENT.register(AccessoryTooltip::append);
        AccessorySidebar.register();
        DoubleJumpClient.register();
        SinkingClient.register();
        // S4 Mimic, registered like Artifacts' ArtifactsFabricClient.
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(
                net.mavenmc.accessories.client.mimic.MimicModel.LAYER_LOCATION,
                net.mavenmc.accessories.client.mimic.MimicModel::createLayer);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(
                net.mavenmc.accessories.client.mimic.MimicModel.CHEST_LAYER_LOCATION,
                net.mavenmc.accessories.client.mimic.MimicModel::createChestLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
                net.mavenmc.accessories.mimic.MimicAndCampsites.MIMIC,
                net.mavenmc.accessories.client.mimic.MimicRenderer::new);
    }

    /**
     * Owner decision 2026-12-07: slots in a sidebar (not hover popups), slot names on hover, no Trinkets item
     * tooltip lines (our own tooltip replaces them). Trinkets Updated has these options only in its client config and
     * no API, so they are set on its config object after it has loaded (client started) and the slot layout is
     * re-selected. Checked against the bundled jar ({@code trinkets_version}).
     */
    static void useSidebarLayout() {
        TrinketsConfig config = TrinketsConfig.instance;
        config.uiStyle = UI_STYLE;
        config.showSlotTooltip = true;
        config.showItemTooltip = false;
        // One column (Trinkets wraps after sidebarHeight slots), like the Accessories mod.
        config.sidebarHeight = SIDEBAR_HEIGHT;
        // TrinketsClient implements an entrypoint interface of a library that is not on our compile classpath,
        // so its static method is called reflectively.
        try {
            Class.forName("eu.pb4.trinkets.impl.client.TrinketsClient").getMethod("updateSlotVisualHandlers")
                    .invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Trinkets Updated changed: cannot select the slot layout", e);
        }
    }
}
