package net.mavenmc.combat.attack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.combat.guard.GuardServer;
import net.mavenmc.combat.network.CombatModePayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Combat mode per player (owner decision 2026-12-05, like Epic Fight's mode switch on R): in combat mode weapons are
 * drawn and attack with their movesets; in travel mode they are shown sheathed and vanilla rules apply (mining,
 * vanilla attacks). Players start in combat mode. Server thread only.
 */
public final class CombatModeServer {
    private static final Set<UUID> TRAVELLING = new HashSet<>();

    private CombatModeServer() {
    }

    public static boolean inCombatMode(ServerPlayer player) {
        return !TRAVELLING.contains(player.getUUID());
    }

    /** The player switched modes. */
    public static void handle(ServerPlayer player, boolean combat) {
        boolean changed = combat ? TRAVELLING.remove(player.getUUID()) : TRAVELLING.add(player.getUUID());
        if (!combat) {
            GuardServer.lower(player);
        }
        if (changed) {
            CombatModePayload payload = new CombatModePayload(player.getId(), combat);
            for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
                if (viewer != player && ServerPlayNetworking.canSend(viewer, CombatModePayload.TYPE)) {
                    ServerPlayNetworking.send(viewer, payload);
                }
            }
        }
    }

    /** A player starts seeing {@code player}: tell them about a sheathed weapon. */
    public static void startTracking(ServerPlayer player, ServerPlayer viewer) {
        if (!inCombatMode(player) && ServerPlayNetworking.canSend(viewer, CombatModePayload.TYPE)) {
            ServerPlayNetworking.send(viewer, new CombatModePayload(player.getId(), false));
        }
    }

    public static void forget(ServerPlayer player) {
        TRAVELLING.remove(player.getUUID());
    }
}
