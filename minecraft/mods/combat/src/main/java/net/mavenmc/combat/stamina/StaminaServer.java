package net.mavenmc.combat.stamina;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.StaminaPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Server side of the stamina (authoritative; Epic Fight's stamina): used by the guard and, when set, by the roll.
 * Kept in memory only – full after a rejoin or respawn. Server thread only.
 */
public final class StaminaServer {
    private static final Map<UUID, StaminaState> STATES = new HashMap<>();
    private static final Map<UUID, Float> SENT = new HashMap<>();

    private StaminaServer() {
    }

    public static StaminaState state(ServerPlayer player, CombatConfig config) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new StaminaState(config.maxStamina()));
    }

    /** How much more stamina actions cost with the player's armor (Epic Fight's weight penalty). */
    public static float costFactor(ServerPlayer player, CombatConfig config) {
        return StaminaState.costFactor(player.getAttributeValue(Attributes.ARMOR), config.weightPenalty() / 100.0F);
    }

    /**
     * Takes stamina for an action (cost before the armor penalty).
     *
     * @return {@code false} if not enough stamina is left (nothing is taken)
     */
    public static boolean tryConsume(ServerPlayer player, CombatConfig config, float cost) {
        boolean taken = state(player, config).tryConsume(cost * costFactor(player, config));
        send(player, config);
        return taken;
    }

    /** An action (attack, guard) pauses the regeneration. */
    public static void action(ServerPlayer player, CombatConfig config) {
        state(player, config).action();
    }

    /** Regenerates the stamina of all players (once per server tick) and sends changes. */
    public static void tick(MinecraftServer server, CombatConfig config, java.util.function.Predicate<ServerPlayer> inAction) {
        if (!config.staminaUsed()) {
            return;
        }
        float regen = config.staminaRegen() / 100.0F;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            state(player, config).tick(config.maxStamina(), regen, inAction.test(player));
            send(player, config);
        }
    }

    /** Fills the stamina (join, respawn). */
    public static void reset(ServerPlayer player, CombatConfig config) {
        state(player, config).set(config.maxStamina(), config.maxStamina());
        SENT.remove(player.getUUID());
        send(player, config);
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
        SENT.remove(player.getUUID());
    }

    /** Sends the stamina to the player when it changed (the client shows it and checks rolls with it). */
    public static void send(ServerPlayer player, CombatConfig config) {
        float stamina = config.staminaUsed() ? state(player, config).stamina() : 0.0F;
        Float last = SENT.get(player.getUUID());
        if (last != null && Math.abs(last - stamina) < 0.01F) {
            return;
        }
        if (ServerPlayNetworking.canSend(player, StaminaPayload.TYPE)) {
            SENT.put(player.getUUID(), stamina);
            ServerPlayNetworking.send(player, new StaminaPayload(config.staminaUsed(), stamina, config.maxStamina(),
                    costFactor(player, config)));
        }
    }

    /** Forces the next {@link #send} (settings or armor changed). */
    public static void resend(ServerPlayer player, CombatConfig config) {
        SENT.remove(player.getUUID());
        send(player, config);
    }
}
