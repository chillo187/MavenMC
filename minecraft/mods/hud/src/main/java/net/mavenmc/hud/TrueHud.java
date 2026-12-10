package net.mavenmc.hud;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.hud.network.EntityDataPayload;
import net.mavenmc.hud.network.ExactPickupPayload;
import net.mavenmc.hud.network.InspectBlockPayload;
import net.mavenmc.hud.network.InspectEntityPayload;
import net.mavenmc.hud.network.InspectContentsPayload;
import net.mavenmc.hud.server.InspectorServer;

/**
 * Common entrypoint of True HUD: the optional server part of the Inspector (package I3). True HUD still works
 * on servers without it – the client only asks when the server has the mod.
 */
public final class TrueHud implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InspectBlockPayload.TYPE, InspectBlockPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(InspectContentsPayload.TYPE, InspectContentsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InspectBlockPayload.TYPE, (payload, context) ->
                InspectorServer.handleBlockRequest(context.player(), payload.pos()));
        PayloadTypeRegistry.serverboundPlay().register(InspectEntityPayload.TYPE, InspectEntityPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EntityDataPayload.TYPE, EntityDataPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(InspectEntityPayload.TYPE, (payload, context) ->
                InspectorServer.handleEntityRequest(context.player(), payload.entityId()));
        PayloadTypeRegistry.clientboundPlay().register(ExactPickupPayload.TYPE, ExactPickupPayload.CODEC);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> InspectorServer.forget(handler.getPlayer()));
    }
}
