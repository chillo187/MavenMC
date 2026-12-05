package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.mavenmc.backpacks.BackpackBlocks;
import net.mavenmc.backpacks.BackpackTier;
import net.mavenmc.backpacks.OpenBackpackPayload;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;

/** Client side of True Backpacks: key B opens the worn backpack (owner decision 2026-12-05). */
public final class TrueBackpacksClient implements ClientModInitializer {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(TrueBackpacks.id("backpacks"));
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.true_backpacks.open", InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B, CATEGORY);
    /** Same darkening as the diamond backpack item's constant tint (tools/backpacks/recolor_enderpack.py). */
    private static final int DIAMOND_TINT = 0xFF989898;

    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(OPEN_KEY);
        ClientTickEvents.END_CLIENT_TICK.register(TrueBackpacksClient::tick);
        BlockTintSource diamond = state -> DIAMOND_TINT;
        BlockColorRegistry.register(List.of(diamond), BackpackBlocks.get(BackpackTier.DIAMOND));
    }

    private static void tick(Minecraft minecraft) {
        while (OPEN_KEY.consumeClick()) {
            if (minecraft.player != null && !minecraft.isPaused()) {
                ClientPlayNetworking.send(OpenBackpackPayload.INSTANCE);
            }
        }
    }
}
