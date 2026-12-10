package net.mavenmc.hud.server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.hud.network.ExactPickupPayload;
import net.minecraft.server.level.ServerPlayer;

/** Server part of the Pick-up Notifier (I3c): reports partial pick-ups (the game sends nothing for them). */
public final class PickupServer {
    private PickupServer() {
    }

    public static void sendExactAmount(ServerPlayer player, int itemEntityId, int amount) {
        if (ServerPlayNetworking.canSend(player, ExactPickupPayload.TYPE)) {
            ServerPlayNetworking.send(player, new ExactPickupPayload(itemEntityId, amount));
        }
    }
}
