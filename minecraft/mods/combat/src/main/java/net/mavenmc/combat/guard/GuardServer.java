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
 * Server side of the guard (Epic Fight's {@code GuardSkill}, without parrying – owner decision 2026-12-05): while the
 * use key is held with a weapon that can guard, melee hits from the front are blocked for stamina. Each block in a
 * row costs more (penalty +0.6, reset 2 seconds after the guard is lowered or when the player hits something); when
 * the stamina is not enough the guard breaks and the player is stunned. Projectiles, explosions, magic, fire and
 * damage that ignores armor are never blocked. Server thread only.
 */
public final class GuardServer {
    /** Epic Fight's guard penalizer (skill parameter). */
    static final float PENALIZER = 0.6F;
    /** Epic Fight: impact of a vanilla hit. */
    static final float VANILLA_IMPACT = 0.5F;
    /** Epic Fight: knockback of a blocked hit. */
    static final double KNOCKBACK = 0.25;
    /** Epic Fight: the penalty is forgotten this long after the guard was lowered. */
    static final int PENALTY_RESET_TICKS = 40;

    private static final net.minecraft.resources.Identifier NONE =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "none");
    private static final Set<UUID> GUARDING = new HashSet<>();
    private static final Map<UUID, Float> PENALTY = new HashMap<>();
    private static final Map<UUID, Long> LAST_GUARD_TICK = new HashMap<>();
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
                && net.mavenmc.combat.attack.CombatModeServer.inCombatMode(player)
                && !AttackServer.isAttacking(player) && guard(player, config).isPresent();
    }

    /** Lowers the guard (key released, attack started, weapon switched, …). */
    public static void lower(ServerPlayer player) {
        if (GUARDING.remove(player.getUUID())) {
            LAST_GUARD_TICK.put(player.getUUID(), player.level().getGameTime());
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

    /** The player hit something: Epic Fight forgets the guard penalty. */
    public static void dealtDamage(ServerPlayer player) {
        PENALTY.remove(player.getUUID());
    }

    /** Once per server tick: keeps guards valid and lets the penalty expire. */
    public static void tick(MinecraftServer server, CombatConfig config) {
        for (UUID id : Set.copyOf(GUARDING)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                GUARDING.remove(id);
            } else if (!canGuard(player, config)) {
                lower(player);
            } else {
                // Guarding is an action: no stamina regeneration while the guard is up (Epic Fight).
                StaminaServer.action(player, config);
                LAST_GUARD_TICK.put(id, player.level().getGameTime());
            }
        }
        if (!PENALTY.isEmpty()) {
            PENALTY.entrySet().removeIf(entry -> {
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                Long last = LAST_GUARD_TICK.get(entry.getKey());
                return player == null || (!GUARDING.contains(entry.getKey()) && last != null
                        && player.level().getGameTime() - last > PENALTY_RESET_TICKS);
            });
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
        float penalty = PENALTY.getOrDefault(player.getUUID(), 0.0F) + PENALIZER;
        PENALTY.put(player.getUUID(), penalty);
        LAST_GUARD_TICK.put(player.getUUID(), player.level().getGameTime());
        boolean afforded = StaminaServer.tryConsume(player, config, penalty * VANILLA_IMPACT);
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
            LAST_GUARD_TICK.put(player.getUUID(), player.level().getGameTime());
            STUNNED_UNTIL.put(player.getUUID(), player.level().getGameTime() + guard.get().breakTicks());
            broadcast(player, GuardStatePayload.Event.BROKEN, guard.get().breakAnimation(), guard.get().breakTicks(), true);
        }
        // Epic Fight cancels the damage of a guard break too; the stagger is the price.
        return true;
    }

    /** Epic Fight: only direct, physical hits can be blocked. */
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
        PENALTY.remove(player.getUUID());
        LAST_GUARD_TICK.remove(player.getUUID());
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
