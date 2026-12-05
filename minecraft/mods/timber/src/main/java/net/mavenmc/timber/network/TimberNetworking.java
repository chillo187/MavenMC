package net.mavenmc.timber.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.mavenmc.timber.fell.ChopSpeed;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Networking of True Timber. The mod works without it on the client (server-side felling); the client part
 * only adds the matching chopping speed.
 */
public final class TimberNetworking {
    private static MinecraftServer server;

    private TimberNetworking() {
    }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(TimberSettingsPayload.TYPE, TimberSettingsPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTED.register(started -> server = started);
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> sendSettings(handler.getPlayer()));
    }

    /** Sends the current rules to one player (if their client has True Timber). */
    public static void sendSettings(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, TimberSettingsPayload.TYPE)) {
            ServerPlayNetworking.send(player, TimberSettingsPayload.of(ChopSpeed.serverRules(player)));
        }
    }

    /** Sends the rules to everyone, e.g. after the config changed. */
    public static void sendSettingsToAll() {
        if (server != null) {
            server.execute(() -> PlayerLookup.all(server).forEach(TimberNetworking::sendSettings));
        }
    }
}
