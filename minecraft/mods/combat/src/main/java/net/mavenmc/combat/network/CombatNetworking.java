package net.mavenmc.combat.network;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.attack.AttackServer;
import net.mavenmc.combat.attack.CombatModeServer;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.dodge.DodgeServer;
import net.mavenmc.combat.guard.GuardServer;
import net.mavenmc.combat.stamina.StaminaServer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Payload registration and the server events of the dodge roll. */
public final class CombatNetworking {
    private static MinecraftServer server;

    private CombatNetworking() {
    }

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(RollRequestPayload.TYPE, RollRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DodgeStatePayload.TYPE, DodgeStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RollAnimationPayload.TYPE, RollAnimationPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AttackPayload.TYPE, AttackPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AttackAnimationPayload.TYPE, AttackAnimationPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CombatRulesPayload.TYPE, CombatRulesPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StaminaPayload.TYPE, StaminaPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CombatModePayload.TYPE, CombatModePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CombatModePayload.TYPE, CombatModePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CombatModePayload.TYPE, (payload, context) ->
                CombatModeServer.handle(context.player(), payload.combat()));
        EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
            if (tracked instanceof ServerPlayer player) {
                CombatModeServer.startTracking(player, viewer);
            }
        });
        PayloadTypeRegistry.serverboundPlay().register(GuardPayload.TYPE, GuardPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(GuardStatePayload.TYPE, GuardStatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(GuardPayload.TYPE, (payload, context) ->
                GuardServer.handleGuard(context.player(), TrueCombat.config(), payload.guarding()));
        ServerPlayNetworking.registerGlobalReceiver(AttackPayload.TYPE, (payload, context) ->
                AttackServer.handleAttack(context.player(), TrueCombat.config(), payload.kind()));

        ServerPlayNetworking.registerGlobalReceiver(RollRequestPayload.TYPE, (payload, context) ->
                DodgeServer.handleRoll(context.player(), payload.directionX(), payload.directionZ(), TrueCombat.config()));

        ServerLifecycleEvents.SERVER_STARTED.register(started -> server = started);
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
        ServerTickEvents.END_SERVER_TICK.register(ticked -> {
            DodgeServer.tick(ticked, TrueCombat.config());
            AttackServer.tick(ticked);
            GuardServer.tick(ticked, TrueCombat.config());
            StaminaServer.tick(ticked, TrueCombat.config(), AttackServer::isAttacking);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> {
            DodgeServer.reset(handler.getPlayer(), TrueCombat.config());
            StaminaServer.reset(handler.getPlayer(), TrueCombat.config());
            sendRules(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, stopped) -> {
            DodgeServer.forget(handler.getPlayer());
            AttackServer.forget(handler.getPlayer());
            GuardServer.forget(handler.getPlayer());
            StaminaServer.forget(handler.getPlayer());
            CombatModeServer.forget(handler.getPlayer());
        });
        // Enchanted armor changes the limits (Multi-Dodge, Acrobat, Longfooted).
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (entity instanceof ServerPlayer player && slot.isArmor()) {
                DodgeServer.equipmentChanged(player);
                StaminaServer.resend(player, TrueCombat.config()); // armor weight changes stamina costs
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            DodgeServer.reset(newPlayer, TrueCombat.config());
            GuardServer.forget(newPlayer);
            StaminaServer.reset(newPlayer, TrueCombat.config());
        });
    }

    /** Tells the clients of players who see {@code roller} to play the roll animation (spec D12). */
    public static void broadcastRoll(ServerPlayer roller, float directionX, float directionZ) {
        RollAnimationPayload payload = new RollAnimationPayload(roller.getId(), directionX, directionZ);
        for (ServerPlayer viewer : PlayerLookup.tracking(roller)) {
            if (viewer != roller && ServerPlayNetworking.canSend(viewer, RollAnimationPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    /** Tells the clients of players who see {@code attacker} to play an attack animation. */
    public static void broadcastAttack(ServerPlayer attacker, Identifier animation, int fadeTicks, float speed, int lockTicks) {
        AttackAnimationPayload payload = new AttackAnimationPayload(attacker.getId(), animation, fadeTicks, speed, lockTicks);
        for (ServerPlayer viewer : PlayerLookup.tracking(attacker)) {
            if (viewer != attacker && ServerPlayNetworking.canSend(viewer, AttackAnimationPayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
    }

    /** Tells a client which combat features run on this server. */
    public static void sendRules(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, CombatRulesPayload.TYPE)) {
            CombatConfig config = TrueCombat.config();
            ServerPlayNetworking.send(player, new CombatRulesPayload(AttackServer.enabled(config), config.weaponTypesByName(),
                    config.guardEnabled() && AttackServer.enabled(config)));
        }
    }

    /** Sends the state to everyone, e.g. after the settings changed. */
    public static void sendStateToAll() {
        if (server != null) {
            server.execute(() -> PlayerLookup.all(server).forEach(player -> {
                DodgeServer.sendState(player, TrueCombat.config());
                StaminaServer.resend(player, TrueCombat.config());
                sendRules(player);
            }));
        }
    }
}
