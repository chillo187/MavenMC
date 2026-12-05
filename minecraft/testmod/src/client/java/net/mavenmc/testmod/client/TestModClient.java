package net.mavenmc.testmod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.mavenmc.testmod.TestMod;
import net.mavenmc.testmod.network.ServerInfoRequestPayload;
import net.mavenmc.testmod.network.ServerInfoResponsePayload;

/**
 * Client-only entrypoint. This source set is never loaded on a dedicated server.
 */
public final class TestModClient implements ClientModInitializer {
    private static final int JOIN_REQUEST_ID = 1;

    @Override
    public void onInitializeClient() {
        // Show the server's answer above the hotbar (action bar).
        ClientPlayNetworking.registerGlobalReceiver(ServerInfoResponsePayload.TYPE, (payload, context) ->
                context.player().sendOverlayMessage(
                        Component.literal("[MavenMC] Server info: " + payload.playersOnline() + " player(s) online")));

        // Ask the server for information after joining, but only if the server has this mod installed.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClientPlayNetworking.canSend(ServerInfoRequestPayload.TYPE)) {
                ClientPlayNetworking.send(new ServerInfoRequestPayload(JOIN_REQUEST_ID));
            }
        });

        TestMod.LOGGER.info("[{}] Client initialization complete.", TestMod.MOD_ID);
    }
}
