package net.mavenmc.hud.server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.hud.network.ExactPickupPayload;
import net.minecraft.server.level.ServerPlayer;

/** Server part of the Pick-up Notifier (I3c): sends the exact amount of a partial pick-up. */
public final class PickupServer {
    private PickupServer() {
    }

    public static void sendExactAmount(ServerPlayer player, int itemEntityId, int amount) {
        if (ServerPlayNetworking.canSend(player, ExactPickupPayload.TYPE)) {
            ServerPlayNetworking.send(player, new ExactPickupPayload(itemEntityId, amount));
        }
    }
}
