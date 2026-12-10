package net.mavenmc.essentials;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.inventory.InventoryActions;
import net.mavenmc.essentials.shulker.BoxActions;
import net.minecraft.resources.Identifier;

/**
 * True Essentials: quality-of-life features (spec docs/specs/TRUE_ESSENTIALS.md). The server part is optional: without
 * it the client does the same work with normal clicks.
 */
public final class TrueEssentials implements ModInitializer {
    public static final String MOD_ID = "true_essentials";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InventoryActionPayload.TYPE, InventoryActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InventoryActionPayload.TYPE, (payload, context) ->
                InventoryActions.perform(context.player(), payload));
        BoxActions.register();
    }
}
