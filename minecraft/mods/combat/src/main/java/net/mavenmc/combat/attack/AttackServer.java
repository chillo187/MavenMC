package net.mavenmc.combat.attack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.CombatNetworking;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.mavenmc.combat.weapon.WeaponType;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Server side of weapon combos (plan section 3.3): validates attack requests, runs the combo state per player and
 * deals the hit at the right moment of the attack. Damage goes through vanilla {@code Player.attack}, so damage
 * attributes, enchantments, critical hits and other mods keep working. Server thread only.
 */
public final class AttackServer {
    private static final Identifier DAMAGE_MODIFIER = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "combo_damage");
    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final Map<UUID, ComboState> STATES = new HashMap<>();
    private static int hitsDealt;

    /** The attack that is running for a player (only players with a running attack are ticked). */
    private record Active(ComboState state, WeaponType type, WeaponAttack attack) {
    }

    /** Animation of a buffered attack, shown to other players when the attack really starts. */
    private record PendingAnimation(long begin, Identifier animation, int fadeTicks, float speed) {
    }

    private static final Map<UUID, PendingAnimation> PENDING = new HashMap<>();

    private AttackServer() {
    }

    /** Whether the attack engine runs (setting on and no other combat mod that animates attacks). */
    public static boolean enabled(CombatConfig config) {
        return config.weaponMovesets() && !TrueCombat.foreignCombatModLoaded();
    }

    /**
     * Handles an attack tap of a player.
     *
     * @return the combo index that started, or -1 if the request was refused
     */
    public static int handleAttack(ServerPlayer player, CombatConfig config) {
        if (!enabled(config) || !player.isAlive() || player.isSpectator() || player.isUsingItem()) {
            return -1;
        }
        Optional<Holder.Reference<WeaponType>> holder = WeaponTypes.of(player.level().registryAccess(), player.getMainHandItem(),
                config.weaponTypesByName());
        if (holder.isEmpty()) {
            return -1;
        }
        WeaponType type = holder.get().value();
        ComboState state = STATES.computeIfAbsent(player.getUUID(), id -> new ComboState());
        long now = player.level().getGameTime();
        int index = state.next(now, type.combo().size(), type.comboWindow());
        if (index < 0) {
            return -1;
        }
        WeaponAttack attack = type.combo().get(index);
        int length = HitMath.durationTicks(player.getCurrentItemAttackStrengthDelay(), attack.duration());
        state.start(index, now, length, HitMath.hitTick(length, attack.hitAt()));
        ACTIVE.put(player.getUUID(), new Active(state, type, attack));
        player.setSprinting(false); // attacks are done from a standstill (the client stops its input)
        float speed = type.playSpeed(player.getAttributeValue(Attributes.ATTACK_SPEED));
        if (state.start() > now) {
            // Buffered tap: the attack starts when the current one has recovered – so does its animation.
            PENDING.put(player.getUUID(), new PendingAnimation(state.start(), attack.animation(), attack.fadeTicks(), speed));
        } else {
            PENDING.remove(player.getUUID());
            CombatNetworking.broadcastAttack(player, attack.animation(), attack.fadeTicks(), speed);
        }
        return index;
    }

    /** Deals due hits and forgets finished attacks (once per server tick). */
    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Active>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Active> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !tickPlayer(player, entry.getValue())) {
                iterator.remove();
            }
        }
    }

    /**
     * Runs one tick of a player's attack.
     *
     * @return {@code true} while the attack is still running
     */
    public static boolean tickPlayer(ServerPlayer player) {
        Active active = ACTIVE.get(player.getUUID());
        return active != null && tickPlayer(player, active);
    }

    private static boolean tickPlayer(ServerPlayer player, Active active) {
        long now = player.level().getGameTime();
        PendingAnimation pending = PENDING.get(player.getUUID());
        if (pending != null && now >= pending.begin()) {
            PENDING.remove(player.getUUID());
            CombatNetworking.broadcastAttack(player, pending.animation(), pending.fadeTicks(), pending.speed());
        }
        if (active.state().takeHit(now) && player.isAlive()) {
            hit(player, active.type(), active.attack());
        }
        return active.state().isAttacking(now);
    }

    private static void hit(ServerPlayer player, WeaponType type, WeaponAttack attack) {
        List<LivingEntity> targets = AttackTargets.find(player, type.reach(), attack);
        if (targets.isEmpty()) {
            return;
        }
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        boolean modified = damage != null && attack.damage() != 1.0F;
        if (modified) {
            damage.addTransientModifier(new AttributeModifier(DAMAGE_MODIFIER, attack.damage() - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        try {
            for (LivingEntity target : targets) {
                player.attack(target);
                hitsDealt++;
            }
        } finally {
            if (modified) {
                damage.removeModifier(DAMAGE_MODIFIER);
            }
        }
    }

    public static void forget(ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        PENDING.remove(player.getUUID());
        STATES.remove(player.getUUID());
    }

    /** Hits dealt since the server started (game tests). */
    public static int hitsDealt() {
        return hitsDealt;
    }
}
