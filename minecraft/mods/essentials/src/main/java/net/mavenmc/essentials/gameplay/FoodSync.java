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
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Sends saturation, exhaustion and the natural regeneration rule to players with True Essentials (package G1, port of
 * AppleSkin's SyncHandler): saturation when it changed (vanilla only sends it at 0), exhaustion when it changed by 0.01
 * or more (vanilla never sends it). Players without the mod get nothing.
 */
public final class FoodSync {
    private static final Map<UUID, Float> LAST_SATURATION = new HashMap<>();
    private static final Map<UUID, Float> LAST_EXHAUSTION = new HashMap<>();
    private static boolean naturalRegeneration = true;

    private FoodSync() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(FoodSyncPayloads.Exhaustion.TYPE, FoodSyncPayloads.Exhaustion.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FoodSyncPayloads.Saturation.TYPE, FoodSyncPayloads.Saturation.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FoodSyncPayloads.NaturalRegeneration.TYPE, FoodSyncPayloads.NaturalRegeneration.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(FoodSync::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> joined(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            LAST_SATURATION.remove(handler.getPlayer().getUUID());
            LAST_EXHAUSTION.remove(handler.getPlayer().getUUID());
        });
    }

    private static void joined(ServerPlayer player) {
        LAST_SATURATION.remove(player.getUUID());
        LAST_EXHAUSTION.remove(player.getUUID());
        // The client assumes true, so only "false" needs to be sent.
        if (!naturalRegeneration && ServerPlayNetworking.canSend(player, FoodSyncPayloads.NaturalRegeneration.TYPE)) {
            ServerPlayNetworking.send(player, new FoodSyncPayloads.NaturalRegeneration(false));
        }
    }

    private static void tick(MinecraftServer server) {
        boolean rule = server.overworld().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
        boolean ruleChanged = rule != naturalRegeneration;
        naturalRegeneration = rule;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!ServerPlayNetworking.canSend(player, FoodSyncPayloads.Saturation.TYPE)) {
                continue;
            }
            if (ruleChanged) {
                ServerPlayNetworking.send(player, new FoodSyncPayloads.NaturalRegeneration(rule));
            }
            float saturation = player.getFoodData().getSaturationLevel();
            Float lastSaturation = LAST_SATURATION.get(player.getUUID());
            if (lastSaturation == null || lastSaturation != saturation) {
                ServerPlayNetworking.send(player, new FoodSyncPayloads.Saturation(saturation));
                LAST_SATURATION.put(player.getUUID(), saturation);
            }
            float exhaustion = ((FoodDataAccessor) player.getFoodData()).trueEssentials$exhaustion();
            Float lastExhaustion = LAST_EXHAUSTION.get(player.getUUID());
            if (lastExhaustion == null || Math.abs(lastExhaustion - exhaustion) >= 0.01F) {
                ServerPlayNetworking.send(player, new FoodSyncPayloads.Exhaustion(exhaustion));
                LAST_EXHAUSTION.put(player.getUUID(), exhaustion);
            }
        }
    }
}
