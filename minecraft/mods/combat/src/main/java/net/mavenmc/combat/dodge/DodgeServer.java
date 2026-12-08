package net.mavenmc.combat.dodge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.CombatNetworking;
import net.mavenmc.combat.network.DodgeStatePayload;
import net.mavenmc.combat.stamina.StaminaState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server side of the dodge roll (authoritative): validation of roll requests, their stamina cost (always
 * {@link StaminaState#ROLL_COST}) and the optional invulnerability. Runs on the server thread only.
 *
 * <p>Player movement is controlled by the client in Minecraft, so the client starts the roll movement itself;
 * the server decides whether the roll counts (stamina, invulnerability) and tells the client the result.
 */
public final class DodgeServer {
    private static final Map<UUID, Long> INVULNERABLE_UNTIL = new HashMap<>();
    /** Game time of each player's last roll: a new roll only when it has finished (no roll chaining). */
    private static final Map<UUID, Long> LAST_ROLL = new HashMap<>();
    /** Players whose armor changed – their state is sent at the end of the tick (attributes are updated by then). */
    private static final Set<UUID> EQUIPMENT_CHANGED = new HashSet<>();

    private DodgeServer() {
    }

    /** Roll distance in blocks: config + Longfooted. */
    public static float distance(ServerPlayer player, CombatConfig config) {
        return (float) (config.rollDistance() + DodgeAttributes.bonus(player, DodgeAttributes.ROLL_DISTANCE));
    }

    /**
     * Handles a roll request of a player.
     *
     * @return {@code true} if the roll counts (its stamina was taken)
     */
    public static boolean handleRoll(ServerPlayer player, float directionX, float directionZ, CombatConfig config) {
        boolean accepted = tryRoll(player, directionX, directionZ, config);
        sendState(player, config);
        return accepted;
    }

    private static boolean tryRoll(ServerPlayer player, float directionX, float directionZ, CombatConfig config) {
        if (!DodgeMath.isValidDirection(directionX, directionZ)) {
            TrueCombat.LOGGER.debug("[{}] Ignored roll of {}: invalid direction.", TrueCombat.MOD_ID, player.getName().getString());
            return false;
        }
        DodgeConditions.Result result = DodgeConditions.check(player, config.dodgeEnabled());
        if (result == DodgeConditions.Result.OK && net.mavenmc.combat.guard.GuardServer.isStunned(player)) {
            result = DodgeConditions.Result.USING_ITEM;
        }
        if (result != DodgeConditions.Result.OK) {
            TrueCombat.LOGGER.debug("[{}] Refused roll of {}: {}.", TrueCombat.MOD_ID, player.getName().getString(), result);
            return false;
        }
        long now = player.level().getGameTime();
        Long last = LAST_ROLL.get(player.getUUID());
        if (last != null && now - last < DodgeMath.MIN_TICKS_BETWEEN_ROLLS - DodgeMath.SERVER_ROLL_TOLERANCE) {
            TrueCombat.LOGGER.debug("[{}] Refused roll of {}: the previous roll is still running.", TrueCombat.MOD_ID, player.getName().getString());
            return false;
        }
        // A roll always costs one arrow of stamina (owner decision 2026-12-08).
        if (!net.mavenmc.combat.stamina.StaminaServer.tryConsume(player, config, StaminaState.ROLL_COST)) {
            return false;
        }
        LAST_ROLL.put(player.getUUID(), now);
        net.mavenmc.combat.guard.GuardServer.lower(player);
        if (config.invulnerabilityTicks() > 0) {
            INVULNERABLE_UNTIL.put(player.getUUID(), now + config.invulnerabilityTicks());
        }
        DodgeEffects.play(player);
        CombatNetworking.broadcastRoll(player, directionX, directionZ);
        player.level().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(),
                6, 0.3, 0.05, 0.3, 0.02);
        return true;
    }

    /** Whether the player is inside the invulnerability window of a roll. */
    public static boolean isInvulnerable(ServerPlayer player) {
        Long until = INVULNERABLE_UNTIL.get(player.getUUID());
        if (until == null) {
            return false;
        }
        if (player.level().getGameTime() >= until) {
            INVULNERABLE_UNTIL.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /** Remembers that the player's armor changed, so the new limits are sent at the end of the tick. */
    public static void equipmentChanged(ServerPlayer player) {
        EQUIPMENT_CHANGED.add(player.getUUID());
    }

    /** Sends the state of players whose armor changed (once per server tick). */
    public static void tick(MinecraftServer server, CombatConfig config) {
        if (!EQUIPMENT_CHANGED.isEmpty()) {
            for (UUID id : EQUIPMENT_CHANGED) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) {
                    sendState(player, config);
                }
            }
            EQUIPMENT_CHANGED.clear();
        }
    }

    /** Forgets the last roll (join, respawn) and sends the state. */
    public static void reset(ServerPlayer player, CombatConfig config) {
        INVULNERABLE_UNTIL.remove(player.getUUID());
        LAST_ROLL.remove(player.getUUID());
        sendState(player, config);
    }

    /** Forgets a player who left the server. */
    public static void forget(ServerPlayer player) {
        INVULNERABLE_UNTIL.remove(player.getUUID());
        LAST_ROLL.remove(player.getUUID());
        EQUIPMENT_CHANGED.remove(player.getUUID());
    }

    /** Sends the current state to the player, if their client has True Combat. */
    public static void sendState(ServerPlayer player, CombatConfig config) {
        if (!ServerPlayNetworking.canSend(player, DodgeStatePayload.TYPE)) {
            return;
        }
        ServerPlayNetworking.send(player, new DodgeStatePayload(config.dodgeEnabled(), distance(player, config), StaminaState.ROLL_COST));
    }
}
