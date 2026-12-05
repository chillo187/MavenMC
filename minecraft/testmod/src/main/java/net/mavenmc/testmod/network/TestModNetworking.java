package net.mavenmc.testmod.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.mavenmc.testmod.TestMod;
import net.mavenmc.testmod.config.TestModConfig;

/**
 * Common/server side of the networking example: payload registration and the server-side receiver.
 * The server validates every request (value range and rate limit) before answering.
 */
public final class TestModNetworking {
    /** Created at startup from {@code requestIntervalTicks} (changing it needs a restart). */
    private static RequestRateLimiter rateLimiter = new RequestRateLimiter(TestModConfig.DEFAULTS.requestIntervalTicks());

    private TestModNetworking() {
    }

    public static void initialize() {
        rateLimiter = new RequestRateLimiter(TestMod.config().requestIntervalTicks());
        PayloadTypeRegistry.serverboundPlay().register(ServerInfoRequestPayload.TYPE, ServerInfoRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ServerInfoResponsePayload.TYPE, ServerInfoResponsePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ServerInfoRequestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            handleRequest(player, payload);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                rateLimiter.forget(handler.getPlayer().getUUID()));
    }

    private static void handleRequest(ServerPlayer player, ServerInfoRequestPayload payload) {
        if (payload.requestId() < 0) {
            TestMod.LOGGER.warn("[{}] Rejected server info request from {}: invalid request id {}",
                    TestMod.MOD_ID, player.getName().getString(), payload.requestId());
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (!rateLimiter.tryAcquire(player.getUUID(), server.getTickCount())) {
            TestMod.LOGGER.debug("[{}] Rate-limited server info request from {}",
                    TestMod.MOD_ID, player.getName().getString());
            return;
        }
        ServerPlayNetworking.send(player, new ServerInfoResponsePayload(payload.requestId(), server.getPlayerCount()));
    }
}
