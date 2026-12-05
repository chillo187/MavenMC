package net.mavenmc.timber.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.timber.TrueTimber;
import net.mavenmc.timber.fell.ChopSpeed;
import net.mavenmc.timber.network.TimberSettingsPayload;

/**
 * Optional client part of True Timber: the chopping speed for big trees matches the server. True Timber is
 * switched on/off and its mode changed only through the settings and commands (owner decision 2026-12-02).
 */
public final class TrueTimberClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(TimberSettingsPayload.TYPE, (payload, context) ->
                ChopSpeed.setClientRules(payload.toRules()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ChopSpeed.setClientRules(null));
        TrueTimber.LOGGER.info("[{}] Client initialization complete.", TrueTimber.MOD_ID);
    }
}
