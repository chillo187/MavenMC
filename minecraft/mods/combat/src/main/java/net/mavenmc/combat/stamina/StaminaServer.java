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
 * Server side of the stamina wheel (authoritative): used by the guard and, when set, by the roll. Kept in memory
 * only – full after a rejoin or respawn. Server thread only.
 */
public final class StaminaServer {
    private static final Map<UUID, StaminaState> STATES = new HashMap<>();
    private static final Map<UUID, StaminaPayload> SENT = new HashMap<>();

    private StaminaServer() {
    }

    public static StaminaState state(ServerPlayer player, CombatConfig config) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new StaminaState(StaminaAttributes.max(player, config)));
    }

    /** How much more stamina actions cost with the player's armor. */
    public static float costFactor(ServerPlayer player, CombatConfig config) {
        return StaminaState.costFactor(player.getAttributeValue(Attributes.ARMOR), config.weightPenalty() / 100.0F);
    }

    /**
     * Takes stamina for an action (cost before the armor penalty).
     *
     * @return {@code false} if not enough stamina is left or the player is exhausted (nothing is taken)
     */
    public static boolean tryConsume(ServerPlayer player, CombatConfig config, float cost) {
        boolean taken = state(player, config).tryConsume(cost * costFactor(player, config));
        send(player, config);
        return taken;
    }

    /** Refills the stamina of all players (once per server tick) and sends changes. */
    public static void tick(MinecraftServer server, CombatConfig config) {
        if (!config.staminaUsed()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            state(player, config).tick(StaminaAttributes.max(player, config), StaminaAttributes.regen(player, config));
            send(player, config);
        }
    }

    /** Fills the stamina (join, respawn). */
    public static void reset(ServerPlayer player, CombatConfig config) {
        float max = StaminaAttributes.max(player, config);
        state(player, config).set(max, max);
        SENT.remove(player.getUUID());
        send(player, config);
    }

    public static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
        SENT.remove(player.getUUID());
    }

    /** Sends the stamina to the player when it changed (the client shows the wheel and checks rolls with it). */
    public static void send(ServerPlayer player, CombatConfig config) {
        StaminaState state = state(player, config);
        boolean used = config.staminaUsed();
        StaminaPayload payload = new StaminaPayload(used, used ? state.stamina() : 0.0F, StaminaAttributes.max(player, config),
                costFactor(player, config), used && state.exhausted());
        StaminaPayload last = SENT.get(player.getUUID());
        if (last != null && last.used() == payload.used() && Math.abs(last.stamina() - payload.stamina()) < 0.01F
                && last.max() == payload.max() && last.costFactor() == payload.costFactor()
                && last.exhausted() == payload.exhausted()) {
            return;
        }
        if (ServerPlayNetworking.canSend(player, StaminaPayload.TYPE)) {
            SENT.put(player.getUUID(), payload);
            ServerPlayNetworking.send(player, payload);
        }
    }

    /** Forces the next {@link #send} (settings or armor changed). */
    public static void resend(ServerPlayer player, CombatConfig config) {
        SENT.remove(player.getUUID());
        send(player, config);
    }
}
