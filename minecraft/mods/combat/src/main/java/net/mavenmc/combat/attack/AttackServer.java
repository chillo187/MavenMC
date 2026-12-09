package net.mavenmc.combat.attack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.mixin.EntityAccessor;
import net.mavenmc.combat.mixin.LivingEntityAccessor;
import net.mavenmc.combat.network.CombatNetworking;
import net.mavenmc.combat.weapon.AttackPhase;
import net.mavenmc.combat.weapon.Moveset;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.mavenmc.combat.weapon.WeaponType;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Server side of weapon attacks (plan section 3.3): validates attack requests, runs the combo state per player and
 * deals the hits. Hit detection: during each hit window the weapon's hit box is swept along the
 * recorded swing; every target it touches is hit once per window, up to the weapon's maximum. Damage goes through
 * vanilla {@code Player.attack} per target, so damage attributes, enchantments, critical hits, durability (one point
 * per target) and other mods keep working. Server thread only.
 */
public final class AttackServer {
    private static final Identifier DAMAGE_MODIFIER = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "combo_damage");
    private static final Map<UUID, Attacker> ATTACKERS = new HashMap<>();
    /** How far the expected position (root motion) may lead the server's position before the server's wins. */
    private static final double MAX_ROOT_LEAD = 1.5;
    /** The client's start position is used if it is this near the server's view (a sprint lags ~0.3 blocks/tick). */
    static final double MAX_ORIGIN_GAP = 2.5;
    /** Farthest aimed target the attack's step is shortened for (the reference uses a 20-block crosshair scan). */
    public static final double MAX_AIM_DISTANCE = 20.0;
    private static int hitsDealt;
    /** Set while True Combat deals a hit: vanilla's sweep attack stays off (the hit boxes replace it). */
    private static boolean dealingHit;

    /** One attack: its data and its progress (targets per hit window). */
    private static final class Running {
        final WeaponAttack attack;
        final Moveset moveset;
        final WeaponType type;
        final long start;
        final float playSpeed;
        final Optional<Swings.Swing> swing;
        final List<Set<LivingEntity>> tried;
        final int[] hits;
        /** Feet position and yaw when the attack began (the attack's own motion is added to them). */
        Vec3 origin;
        float originYaw;
        /** How far the server's view lagged behind the client's start (the allowed lead grows by it). */
        double lag;
        /** Entity the player aimed at: the attack's step stops in front of it (null: the full step). */
        LivingEntity target;
        /** Combo, dash or air attack. */
        Moveset.Kind kind = Moveset.Kind.COMBO;

        Running(WeaponAttack attack, Moveset moveset, WeaponType type, long start, float playSpeed) {
            this.attack = attack;
            this.moveset = moveset;
            this.type = type;
            this.start = start;
            this.playSpeed = playSpeed;
            this.swing = Swings.get(attack.animation());
            int phases = attack.hitPhases().size();
            this.tried = new java.util.ArrayList<>(phases);
            for (int i = 0; i < phases; i++) {
                tried.add(new HashSet<>());
            }
            this.hits = new int[phases];
        }

        void begin(ServerPlayer player) {
            origin = player.position();
            originYaw = player.getYRot();
        }

        /**
         * Where the player stands at animation time {@code t}: the start plus the attack's root motion. The client
         * moves its player along the animation and the server learns of it a little later, so the hit boxes follow
         * the animation instead of the lagging position – unless the player was stopped (wall, knockback).
         */
        Vec3 position(ServerPlayer player, float t) {
            if (swing.isEmpty() || origin == null) {
                return player.position();
            }
            double[] root = RootTrace.apply(swing.get().rootAt(t), traceScale(player));
            double[] offset = ObbMath.toWorldOffset(root[0], 0.0, root[2], originYaw);
            Vec3 expected = new Vec3(origin.x + offset[0], player.getY(), origin.z + offset[2]);
            double dx = expected.x - player.getX();
            double dz = expected.z - player.getZ();
            double lead = MAX_ROOT_LEAD + lag;
            return dx * dx + dz * dz > lead * lead ? player.position() : expected;
        }

        /** Root motion scale towards the aimed target (the same as on the client). */
        float traceScale(ServerPlayer player) {
            if (target == null || !target.isAlive() || swing.isEmpty() || origin == null || !RootTrace.traces(kind)) {
                return 1.0F;
            }
            double[] end = swing.get().rootAt(swing.get().length());
            return RootTrace.scale(origin.x, origin.z, originYaw, target.getX(), target.getZ(),
                    target.getBbWidth() + player.getBbWidth(), type.impact().reach(), Math.hypot(end[0], end[2]));
        }

        /** Animation time (seconds at normal speed) at a game tick. */
        float time(long tick) {
            return (tick - start) * playSpeed / 20.0F;
        }
    }

    /** Combo state, the running attack and a buffered next one of a player. */
    private static final class Attacker {
        final ComboState state = new ComboState(ComboState.BUFFER_TICKS + ComboState.SERVER_EXTRA_TICKS);
        Running current;
        Running next;
    }

    private AttackServer() {
    }

    /** Whether the attack engine runs (setting on and no other combat mod that animates attacks). */
    public static boolean enabled(CombatConfig config) {
        return config.weaponMovesets() && !TrueCombat.foreignCombatModLoaded();
    }

    /**
     * Handles an attack tap of a player.
     *
     * @param requested kind the client chose from its movement (checked against the server's view)
     * @return the combo index that started (dash and air attacks: the unchanged combo index), or -1 if refused
     */
    public static int handleAttack(ServerPlayer player, CombatConfig config, Moveset.Kind requested) {
        return handleAttack(player, config, requested, -1);
    }

    /**
     * Handles an attack tap of a player that aims at an entity.
     *
     * @param targetId entity the client aims at (-1: none); the attack's forward step stops in front of it
     */
    public static int handleAttack(ServerPlayer player, CombatConfig config, Moveset.Kind requested, int targetId) {
        return handleAttack(player, config, requested, targetId, null, player.getYRot());
    }

    /**
     * Handles an attack tap with the position the client stood at when it tapped.
     *
     * @param clientOrigin where the client stood (null: unknown); used for an attack that starts now if it is near the
     *                     server's view – a running player's position reaches the server a few ticks late, and hit
     *                     boxes from the lagging position fell short of the target (dash attacks missed)
     * @param clientYaw    the client's yaw at the tap
     */
    public static int handleAttack(ServerPlayer player, CombatConfig config, Moveset.Kind requested, int targetId,
                                   Vec3 clientOrigin, float clientYaw) {
        if (!enabled(config) || !player.isAlive() || player.isSpectator() || player.isUsingItem()
                || net.mavenmc.combat.guard.GuardServer.isStunned(player)) {
            return -1;
        }
        Optional<WeaponTypes.Wielding> wielding = WeaponTypes.wielding(player.level().registryAccess(), player,
                config.weaponTypesByName());
        if (wielding.isEmpty()) {
            return -1;
        }
        WeaponType type = wielding.get().type();
        Moveset moveset = wielding.get().moveset();
        Attacker attacker = ATTACKERS.computeIfAbsent(player.getUUID(), id -> new Attacker());
        ComboState state = attacker.state;
        long now = player.level().getGameTime();
        boolean nearClient = clientOrigin != null && clientOrigin.distanceToSqr(player.position()) <= MAX_ORIGIN_GAP * MAX_ORIGIN_GAP;
        Moveset.Kind kind = plausible(player, requested, nearClient ? clientOrigin : null) ? requested : Moveset.Kind.COMBO;
        Optional<WeaponAttack> special = moveset.special(kind);
        WeaponAttack attack;
        float speed;
        if (special.isPresent()) {
            if (!state.ready(now)) {
                return -1;
            }
            attack = special.get();
            speed = type.playSpeed(attack, player.getAttributeValue(Attributes.ATTACK_SPEED));
            state.startSpecial(now, attack.lengthTicks(speed));
        } else {
            int index = state.next(now, moveset.combo().size(), type.comboWindow());
            if (index < 0) {
                return -1;
            }
            attack = moveset.combo().get(index);
            speed = type.playSpeed(attack, player.getAttributeValue(Attributes.ATTACK_SPEED));
            state.start(index, now, attack.lengthTicks(speed));
        }
        Running running = new Running(attack, moveset, type, state.start(), speed);
        running.target = aimedTarget(player, targetId);
        running.kind = special.isPresent() ? kind : Moveset.Kind.COMBO;
        // An attack lowers the guard (it costs no stamina and does not stop the refill).
        net.mavenmc.combat.guard.GuardServer.lower(player);
        player.setSprinting(false); // attacks are done from a standstill (the client stops its input)
        if (running.start > now) {
            // Buffered tap: the attack starts when the current one has recovered – so does its animation.
            attacker.next = running;
        } else {
            running.begin(player);
            if (nearClient) {
                running.lag = Math.sqrt(clientOrigin.distanceToSqr(player.position()));
                running.origin = clientOrigin;
                running.originYaw = clientYaw;
            }
            attacker.current = running;
            attacker.next = null;
            CombatNetworking.broadcastAttack(player, attack.animation(), attack.fadeTicks(), speed, attack.lengthTicks(speed));
        }
        return state.index();
    }

    /**
     * Whether the attack kind the client asked for fits what the server sees. The client stops sprinting when it
     * attacks, but the server learns that only after the attack request. A jump reaches the server a tick late too:
     * a jump attack right after jumping counts when the client already stands higher than the server's view
     * ({@code clientOrigin}: the accepted client position, or null) – otherwise the server ran a ground combo while
     * the client showed the jump attack, and its hits went elsewhere.
     */
    private static boolean plausible(ServerPlayer player, Moveset.Kind kind, Vec3 clientOrigin) {
        return switch (kind) {
            case COMBO -> true;
            case DASH -> player.isSprinting();
            case AIR -> !player.isInWater() && (!player.onGround() || clientOrigin != null && clientOrigin.y > player.getY() + 0.05);
        };
    }

    /** Deals due hits and forgets finished attacks (once per server tick). */
    public static void tick(MinecraftServer server) {
        if (ATTACKERS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Attacker>> iterator = ATTACKERS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Attacker> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
            } else {
                tickPlayer(player, entry.getValue());
            }
        }
    }

    /**
     * Runs one tick of a player's attack.
     *
     * @return {@code true} while an attack is still running
     */
    public static boolean tickPlayer(ServerPlayer player) {
        Attacker attacker = ATTACKERS.get(player.getUUID());
        return attacker != null && tickPlayer(player, attacker);
    }

    private static boolean tickPlayer(ServerPlayer player, Attacker attacker) {
        long now = player.level().getGameTime();
        if (attacker.next != null && now >= attacker.next.start) {
            // The buffered attack takes over in this tick: first the ending attack's last tick of hit windows (a
            // window at the very end of an attack was skipped when attacks were chained by fast clicking).
            Running ending = attacker.current;
            if (ending != null && player.isAlive() && now > ending.start) {
                // Up to its recovery: the attack's tick length is rounded and can end a moment before it.
                hitWindows(player, ending, ending.time(now - 1), Math.max(ending.time(now), ending.attack.recovery()));
            }
            attacker.current = attacker.next;
            attacker.next = null;
            attacker.current.begin(player);
            CombatNetworking.broadcastAttack(player, attacker.current.attack.animation(), attacker.current.attack.fadeTicks(),
                    attacker.current.playSpeed, attacker.current.attack.lengthTicks(attacker.current.playSpeed));
        }
        Running running = attacker.current;
        if (running != null && player.isAlive() && now > running.start) {
            hitWindows(player, running, running.time(now - 1), running.time(now));
        }
        return attacker.state.isAttacking(now);
    }

    /** Hits what the attack touches between two animation times. */
    private static void hitWindows(ServerPlayer player, Running running, float previous, float current) {
        List<AttackPhase> phases = running.attack.hitPhases();
        for (int i = 0; i < phases.size(); i++) {
            AttackPhase phase = phases.get(i);
            if (previous <= phase.from() && current > phase.from()) {
                CombatSounds.swing(player, running.type, running.attack);
            }
            if (current < phase.from() || previous >= phase.to() || running.hits[i] >= running.moveset.maxTargets()) {
                continue;
            }
            List<LivingEntity> targets;
            if (running.swing.isPresent()) {
                float from = Math.max(previous, phase.from());
                float to = Math.min(current, phase.to());
                targets = AttackTargets.sweep(player, t -> running.position(player, t), running.swing.get(), phase,
                        phase.collider().orElse(running.type.collider()), from, to, running.playSpeed, running.tried.get(i));
            } else {
                // No swing data (e.g. a data pack animation): one cone test in the middle of the window.
                float middle = (phase.from() + phase.to()) / 2;
                if (previous > middle || current < middle) {
                    continue;
                }
                targets = AttackTargets.cone(player, running.type.reach(), running.attack, running.tried.get(i));
            }
            for (LivingEntity target : targets) {
                if (running.hits[i] >= running.moveset.maxTargets()) {
                    break;
                }
                running.tried.get(i).add(target);
                hit(player, target, running.attack.damage() * phase.damage(), phase.hand(), running.type);
                running.hits[i]++;
            }
        }
    }

    /** The aimed entity of an attack if it is plausible (alive, near, visible); otherwise none. */
    private static LivingEntity aimedTarget(ServerPlayer player, int targetId) {
        if (targetId < 0 || !(player.level().getEntity(targetId) instanceof LivingEntity target) || !target.isAlive()
                || target == player || target.distanceToSqr(player) > MAX_AIM_DISTANCE * MAX_AIM_DISTANCE
                || !player.hasLineOfSight(target)) {
            return null;
        }
        return target;
    }

    /**
     * Deals one hit through vanilla's player attack. The attack always has full strength (there is no attack
     * cooldown; the attack speed sets the animation speed instead), targets keep no hurt cooldown from it (so the
     * next hit window and other attackers can hit again), and off-hand hits use the off-hand item.
     */
    private static void hit(ServerPlayer player, LivingEntity target, float damageFactor, AttackPhase.Hand hand, WeaponType type) {
        boolean offHand = hand == AttackPhase.Hand.OFF && !player.getOffhandItem().isEmpty();
        float impact = Impacts.of(offHand ? player.getOffhandItem() : player.getMainHandItem(), type, player.registryAccess());
        float healthBefore = target.getHealth();
        if (offHand) {
            swapHands(player);
        }
        AttributeInstance damage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        boolean modified = damage != null && damageFactor != 1.0F;
        if (modified) {
            damage.addTransientModifier(new AttributeModifier(DAMAGE_MODIFIER, damageFactor - 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        EntityAccessor cooldown = (EntityAccessor) target;
        int invulnerableBefore = cooldown.trueCombat$getInvulnerableTime();
        try {
            ((LivingEntityAccessor) player).trueCombat$setAttackStrengthTicker(Integer.MAX_VALUE / 2);
            cooldown.trueCombat$setInvulnerableTime(0);
            dealingHit = true;
            player.attack(target);
            hitsDealt++;
        } finally {
            dealingHit = false;
            cooldown.trueCombat$setInvulnerableTime(invulnerableBefore);
            if (modified) {
                damage.removeModifier(DAMAGE_MODIFIER);
            }
            if (offHand) {
                swapHands(player);
            }
        }
        // Hit stun: a mob that took damage stops for a moment and cannot attack.
        if (target instanceof net.minecraft.world.entity.Mob mob && target.isAlive() && target.getHealth() < healthBefore) {
            StunServer.hit(mob, impact);
        }
    }

    /**
     * Swaps the main and off hand items together with their main-hand attribute modifiers (attack damage and speed),
     * without the equip events of a real swap. Called twice around an off-hand hit.
     */
    private static void swapHands(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        main.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> remove(player, attribute, modifier));
        off.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> add(player, attribute, modifier));
        inventory.setItem(inventory.getSelectedSlot(), off);
        inventory.setItem(Inventory.SLOT_OFFHAND, main);
    }

    private static void remove(ServerPlayer player, Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(modifier.id());
        }
    }

    private static void add(ServerPlayer player, Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(modifier);
        }
    }

    /** Whether True Combat is dealing a hit right now (vanilla's sweep attack is skipped then). */
    public static boolean dealingHit() {
        return dealingHit;
    }

    /** Whether the player's attack is running (until its recovery). */
    public static boolean isAttacking(ServerPlayer player) {
        Attacker attacker = ATTACKERS.get(player.getUUID());
        return attacker != null && attacker.state.isAttacking(player.level().getGameTime());
    }

    public static void forget(ServerPlayer player) {
        ATTACKERS.remove(player.getUUID());
    }

    /** Hits dealt since the server started (game tests). */
    public static int hitsDealt() {
        return hitsDealt;
    }
}
