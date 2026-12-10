package net.mavenmc.essentials.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.inventory.ClickRunner;
import net.mavenmc.essentials.client.inventory.InventoryScreens;
import net.mavenmc.essentials.client.marker.MarkRenderer;
import net.mavenmc.essentials.client.marker.NewItemMarks;
import net.mavenmc.essentials.client.refill.AutoRefill;
import net.mavenmc.essentials.client.shulker.BoxClient;
import net.mavenmc.essentials.client.shulker.BoxTooltips;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.minecraft.client.KeyMapping;

/** Client side of True Essentials. */
public final class TrueEssentialsClient implements ClientModInitializer {
    public static final ManagedConfig<EssentialsConfig> CONFIG =
            ManagedConfig.register(EssentialsConfig.MOD_ID, EssentialsConfig.SPEC, EssentialsConfig.SETTINGS);

    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TrueEssentials.id("essentials"));
    /** Works only inside inventory screens, so it does not clash with keys used in the world (True Combat's R). */
    public static final KeyMapping SORT_KEY = new KeyMapping("key.true_essentials.sort", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_R, CATEGORY);

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(SORT_KEY);
        InventoryScreens.register();
        ClickRunner.register();
        AutoRefill.register();
        NewItemMarks.register();
        MarkRenderer.register();
        BoxClient.register();
        BoxTooltips.register();
    }
}
