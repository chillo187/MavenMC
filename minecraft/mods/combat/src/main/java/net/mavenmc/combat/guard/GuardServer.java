package net.mavenmc.combat.guard;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.combat.attack.AttackServer;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.GuardStatePayload;
import net.mavenmc.combat.stamina.StaminaServer;
import net.mavenmc.combat.stamina.StaminaState;
import net.mavenmc.combat.weapon.Guard;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of the guard ({@code GuardSkill}, without parrying – owner decision 2026-12-05): while the
 * use key is held with a weapon that can guard, melee hits from the front are blocked for stamina: every blocked hit
 * costs {@link StaminaState#BLOCK_COST} (owner decision 2026-12-08); when the stamina is not enough the guard breaks
 * and the player is stunned. Projectiles, explosions, magic, fire and
 * damage that ignores armor are never blocked. Server thread only.
 */
public final class GuardServer {
    /** knockback of a blocked hit. */
    static final double KNOCKBACK = 0.25;

    private static final net.minecraft.resources.Identifier NONE =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "none");
    private static final Set<UUID> GUARDING = new HashSet<>();
    private static final Map<UUID, Long> STUNNED_UNTIL = new HashMap<>();

    private GuardServer() {
    }

    /** The guard of what the player holds, if it can guard and the feature is on. */
    public static Optional<Guard> guard(ServerPlayer player, CombatConfig config) {
        if (!config.guardEnabled() || !AttackServer.enabled(config)) {
            return Optional.empty();
        }
        return WeaponTypes.wielding(player.level().registryAccess(), player, config.weaponTypesByName())
                .flatMap(wielding -> wielding.moveset().guard());
    }

    /** Handles the client's guard key state. */
    public static void handleGuard(ServerPlayer player, CombatConfig config, boolean down) {
        if (down && canGuard(player, config)) {
            if (GUARDING.add(player.getUUID())) {
                guard(player, config).ifPresent(guard -> broadcast(player, GuardStatePayload.Event.RAISED, guard.animation(), 0, false));
            }
        } else {
            lower(player);
        }
    }

    private static boolean canGuard(ServerPlayer player, CombatConfig config) {
        return player.isAlive() && !player.isSpectator() && player.onGround() && !isStunned(player)
                && !AttackServer.isAttacking(player) && guard(player, config).isPresent();
    }

    /** Lowers the guard (key released, attack started, weapon switched, …). */
    public static void lower(ServerPlayer player) {
        if (GUARDING.remove(player.getUUID())) {
            broadcast(player, GuardStatePayload.Event.LOWERED, NONE, 0, false);
        }
    }

    public static boolean isGuarding(ServerPlayer player) {
        return GUARDING.contains(player.getUUID());
    }

    public static boolean isStunned(ServerPlayer player) {
        Long until = STUNNED_UNTIL.get(player.getUUID());
        if (until == null) {
            return false;
        }
        if (player.level().getGameTime() >= until) {
            STUNNED_UNTIL.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /** Once per server tick: keeps guards valid. */
    public static void tick(MinecraftServer server, CombatConfig config) {
        for (UUID id : Set.copyOf(GUARDING)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                GUARDING.remove(id);
            } else if (!canGuard(player, config)) {
                // Holding the guard costs nothing and does not stop the refill; only blocked hits cost stamina.
                lower(player);
            }
        }
    }

    /**
     * Damage hook: blocks the hit if the player guards against it.
     *
     * @return {@code true} if the damage must not apply
     */
    public static boolean tryBlock(ServerPlayer player, DamageSource source, CombatConfig config) {
        if (!isGuarding(player) || !blockable(source)) {
            return false;
        }
        Entity offender = source.getEntity();
        Vec3 from = source.getSourcePosition();
        if (offender == null || from == null || !inFront(player, from)) {
            return false;
        }
        Optional<Guard> guard = guard(player, config);
        if (guard.isEmpty()) {
            return false;
        }
        boolean afforded = StaminaServer.tryConsume(player, config, StaminaState.BLOCK_COST);
        // Pushed back a little, away from the attacker (the client moves its player: send the new motion).
        Vec3 away = new Vec3(player.getX() - offender.getX(), 0.0, player.getZ() - offender.getZ());
        if (away.lengthSqr() > 1.0E-6) {
            player.setDeltaMovement(player.getDeltaMovement().add(away.normalize().scale(KNOCKBACK)));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        }
        if (afforded) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS, 1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F);
            broadcast(player, GuardStatePayload.Event.BLOCKED, guard.get().hit(), 0, true);
        } else {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BREAK,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            GUARDING.remove(player.getUUID());
            STUNNED_UNTIL.put(player.getUUID(), player.level().getGameTime() + guard.get().breakTicks());
            broadcast(player, GuardStatePayload.Event.BROKEN, guard.get().breakAnimation(), guard.get().breakTicks(), true);
        }
        // A guard break cancels the damage too; the stagger is the price.
        return true;
    }

    /** only direct, physical hits can be blocked. */
    static boolean blockable(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypeTags.BYPASSES_ARMOR)
                && !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION)
                && !source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC) && !source.is(DamageTypeTags.IS_FIRE);
    }

    /** Whether a point lies in front of the player (horizontal view direction). */
    static boolean inFront(ServerPlayer player, Vec3 from) {
        Vec3 view = player.getViewVector(1.0F);
        Vec3 flat = new Vec3(view.x, 0.0, view.z);
        Vec3 to = from.subtract(player.position());
        return flat.lengthSqr() > 1.0E-6 && to.x * flat.x + to.z * flat.z > 0.0;
    }

    public static void forget(ServerPlayer player) {
        GUARDING.remove(player.getUUID());
        STUNNED_UNTIL.remove(player.getUUID());
    }

    private static void broadcast(ServerPlayer player, GuardStatePayload.Event event, net.minecraft.resources.Identifier animation,
                                  int ticks, boolean includeSelf) {
        GuardStatePayload payload = new GuardStatePayload(player.getId(), event, animation, ticks);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            if (viewer != player && ServerPlayNetworking.canSend(viewer, GuardStatePayload.TYPE)) {
                ServerPlayNetworking.send(viewer, payload);
            }
        }
        if (includeSelf && ServerPlayNetworking.canSend(player, GuardStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
