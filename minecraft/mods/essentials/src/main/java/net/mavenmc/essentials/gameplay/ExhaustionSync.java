package net.mavenmc.essentials.gameplay;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.essentials.mixin.FoodDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Sends every player with True Essentials their exhaustion when it changed (package G1, as AppleSkin syncs it). */
public final class ExhaustionSync {
    /** Smaller changes are not sent; the bar is 81 pixels for 4 exhaustion. */
    private static final float STEP = 0.02F;
    private static final Map<UUID, Float> SENT = new HashMap<>();

    private ExhaustionSync() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(ExhaustionPayload.TYPE, ExhaustionPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(ExhaustionSync::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SENT.remove(handler.getPlayer().getUUID()));
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            float exhaustion = ((FoodDataAccessor) player.getFoodData()).trueEssentials$exhaustion();
            Float sent = SENT.get(player.getUUID());
            if ((sent == null || Math.abs(sent - exhaustion) >= STEP) && ServerPlayNetworking.canSend(player, ExhaustionPayload.TYPE)) {
                SENT.put(player.getUUID(), exhaustion);
                ServerPlayNetworking.send(player, new ExhaustionPayload(exhaustion));
            }
        }
    }
}
