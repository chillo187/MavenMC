package net.mavenmc.essentials.client.beam;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Wires up the loot beams (package G3): toggle key (unbound), motes and sounds per tick, the settings screen. */
public final class LootBeamsClient {
    /** Unbound by default, so it never clashes with other keys (as in Loot Beams by Vitral). */
    public static final KeyMapping TOGGLE_KEY = new KeyMapping("key.true_essentials.loot_beams", InputConstants.UNKNOWN.getValue(),
            TrueEssentialsClient.CATEGORY);

    private LootBeamsClient() {
    }

    public static void register() {
        KeyMappingHelper.registerKeyMapping(TOGGLE_KEY);
        EssentialsConfig.setBeamScreenOpener(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(() -> minecraft.gui.setScreen(new LootBeamScreen(minecraft.gui.screen())));
        });
        TrueEssentialsClient.CONFIG.addListener(config -> ItemColour.clear());
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (TOGGLE_KEY.consumeClick()) {
                toggle(minecraft);
            }
            ShaderSupport.tick();
            Motes.tick(minecraft);
        });
    }

    private static void toggle(Minecraft minecraft) {
        EssentialsConfig config = TrueEssentialsClient.CONFIG.get();
        boolean on = !config.beams().enabled();
        TrueEssentialsClient.CONFIG.save(config.with(config.beams().withEnabled(on)));
        minecraft.gui.hud.setOverlayMessage(Component.translatable(on ? "true_essentials.beams.on" : "true_essentials.beams.off"), false);
    }
}
