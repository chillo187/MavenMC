package net.mavenmc.enchanting.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.enchanting.TrueEnchanting;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.mavenmc.enchanting.client.table.FloatingItemsRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.mavenmc.enchanting.network.Rules;
import net.mavenmc.enchanting.network.RulesPayload;

/** Client entrypoint of True Enchanting: receives the server's rules, draws items kept in enchanting tables. */
public final class TrueEnchantingClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(RulesPayload.TYPE, (payload, context) -> Rules.setFromServer(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Rules.setFromServer(null));
        // Book as in vanilla plus the item and lapis kept in the table (spec 3.2).
        BlockEntityRendererRegistry.register(enchantingTable(), FloatingItemsRenderer::new);
        // Smartstop and Glider on elytra (spec 3.5).
        ClientTickEvents.END_CLIENT_TICK.register(ElytraControl::tick);
        TrueEnchanting.LOGGER.info("[{}] Client initialization complete.", TrueEnchanting.MOD_ID);
    }

    @SuppressWarnings("unchecked")
    private static BlockEntityType<EnchantingTableBlockEntity> enchantingTable() {
        return (BlockEntityType<EnchantingTableBlockEntity>) BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(
                Identifier.withDefaultNamespace("enchanting_table"));
    }
}
