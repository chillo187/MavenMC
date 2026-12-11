package net.mavenmc.essentials;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.essentials.building.ArmorStands;
import net.mavenmc.essentials.building.Bookshelves;
import net.mavenmc.essentials.building.Climbing;
import net.mavenmc.essentials.building.ItemFrames;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.gameplay.ExhaustionSync;
import net.mavenmc.essentials.inventory.InventoryActionPayload;
import net.mavenmc.essentials.inventory.InventoryActions;
import net.mavenmc.essentials.shulker.BoxActions;
import net.mavenmc.essentials.stacking.Stacking;
import net.minecraft.resources.Identifier;

/**
 * True Essentials: quality-of-life features (spec docs/specs/TRUE_ESSENTIALS.md). The server part is optional: without
 * it the client does the same work with normal clicks.
 */
public final class TrueEssentials implements ModInitializer {
    public static final String MOD_ID = "true_essentials";
    /** Settings of all packages; read on the server too (stack sizes, package E6). */
    public static final ManagedConfig<EssentialsConfig> CONFIG =
            ManagedConfig.register(EssentialsConfig.MOD_ID, EssentialsConfig.SPEC, EssentialsConfig.SETTINGS);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InventoryActionPayload.TYPE, InventoryActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InventoryActionPayload.TYPE, (payload, context) ->
                InventoryActions.perform(context.player(), payload));
        BoxActions.register();
        Stacking.register(CONFIG);
        ItemFrames.register();
        Climbing.register();
        ArmorStands.register();
        Bookshelves.register();
        ExhaustionSync.register();
    }
}
