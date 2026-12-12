package net.mavenmc.enchanting.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.enchanting.TrueEnchanting;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.mavenmc.enchanting.client.table.FloatingItemsRenderer;
import net.mavenmc.enchanting.client.table.TableRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.mavenmc.enchanting.network.RerollRulesPayload;

/** Client entrypoint of True Enchanting: receives the enchanting table rules of the server. */
public final class TrueEnchantingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(RerollRulesPayload.TYPE, (payload, context) -> TableRules.set(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TableRules.set(null));
        // Book as in vanilla plus the item and lapis kept in the table (spec 3.2).
        BlockEntityRendererRegistry.register(enchantingTable(), FloatingItemsRenderer::new);
        TrueEnchanting.LOGGER.info("[{}] Client initialization complete.", TrueEnchanting.MOD_ID);
    }

    @SuppressWarnings("unchecked")
    private static BlockEntityType<EnchantingTableBlockEntity> enchantingTable() {
        return (BlockEntityType<EnchantingTableBlockEntity>) BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(
                Identifier.withDefaultNamespace("enchanting_table"));
    }
}
