package net.mavenmc.combat.client;

import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.combat.attack.ComboState;
import net.mavenmc.combat.attack.ObbMath;
import net.mavenmc.combat.attack.RootTrace;
import net.mavenmc.combat.attack.Swings;
import net.mavenmc.combat.network.AttackPayload;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.Moveset;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.mavenmc.combat.weapon.WeaponType;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of weapon attacks: replaces the vanilla attack click while a weapon (or the empty hand) is held and
 * the server runs the attack engine. The animation starts at once and moves the player by its root motion
 * (the step into a slash, the lunge of a dash attack); the server decides about the hits.
 */
public final class AttackClient {
    /** sprinting this long turns an attack into a dash attack. */
    static final int MIN_SPRINT_TICKS_FOR_DASH = 8;
    /** an air attack needs the player to still rise or float (not to fall). */
    static final double MIN_AIR_ATTACK_Y_VELOCITY = -0.05;

    private static CombatRulesPayload rules;
    private static final ComboState COMBO = new ComboState();
    private static int attacksStarted;
    private static int sprintTicks;
    private static Started current;
    private static Started pending;
    /** Direction of the running attack's own motion (turning is locked during an attack). */
    private static float currentYaw;

    /** An attack of the own player: when it starts and how it moves the player. */
    private record Started(long begin, WeaponAttack attack, float speed, int length, Optional<Swings.Swing> swing,
                           boolean rootMotion, Moveset.Kind kind, net.minecraft.world.entity.LivingEntity target, float reach) {
    }

    /** Where the running attack began (its root motion is shortened towards the aimed target from here). */
    private static Vec3 currentOrigin = Vec3.ZERO;

    private AttackClient() {
    }

    public static void accept(CombatRulesPayload payload) {
        rules = payload;
    }

    /** Rules of the server, or {@code null} if it does not run True Combat. */
    public static CombatRulesPayload rules() {
        return rules;
    }

    public static void reset() {
        rules = null;
        pending = null;
        current = null;
        sprintTicks = 0;
        COMBO.reset();
    }

    /**
     * Called instead of vanilla's attack click.
     *
     * @return {@code true} if True Combat handled the click (vanilla must not attack)
     */
    public static boolean onAttackPressed(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (rules == null || !rules.weaponMovesets() || player == null || minecraft.level == null || player.isUsingItem()
                || player.isSpectator()) {
            return false;
        }
        if (GuardClient.isStunned(minecraft)) {
            return true; // staggered after a guard break: no attack, no vanilla swing
        }
        Optional<WeaponTypes.Wielding> wielding = WeaponTypes.wielding(minecraft.level.registryAccess(), player,
                rules.weaponTypesByName());
        if (wielding.isEmpty() || maceSmash(player)) {
            return false;
        }
        // Looking at an entity that is no opponent (item frame, painting, armor stand, boat, minecart, …): vanilla's
        // attack click stays, so a frame drops its item and a boat breaks (request of True Essentials, 2026-12-11).
        if (minecraft.hitResult instanceof net.minecraft.world.phys.EntityHitResult entityHit
                && (!(entityHit.getEntity() instanceof net.minecraft.world.entity.LivingEntity)
                || entityHit.getEntity() instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
            return false;
        }
        // Looking at a block: vanilla mining stays – except for blocks without collision (grass, flowers, cobwebs, …)
        // with an enemy behind them, which weapons swing through. The empty hand still picks them.
        if (minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.BLOCK
                && !swingsThrough(minecraft, player)) {
            return false;
        }
        WeaponType type = wielding.get().type();
        Moveset moveset = wielding.get().moveset();
        long now = minecraft.level.getGameTime();
        Moveset.Kind kind = kind(player, moveset);
        WeaponAttack attack;
        float speed;
        if (kind != Moveset.Kind.COMBO) {
            if (!COMBO.ready(now)) {
                return true; // attack still running: ignore the click instead of a vanilla swing
            }
            attack = moveset.special(kind).orElseThrow();
            speed = type.playSpeed(attack, player.getAttributeValue(Attributes.ATTACK_SPEED));
            COMBO.startSpecial(now, attack.lengthTicks(speed));
        } else {
            int index = COMBO.next(now, moveset.combo().size(), type.comboWindow());
            if (index < 0) {
                return true;
            }
            attack = moveset.combo().get(index);
            speed = type.playSpeed(attack, player.getAttributeValue(Attributes.ATTACK_SPEED));
            COMBO.start(index, now, attack.lengthTicks(speed));
        }
        net.minecraft.world.entity.LivingEntity target = aimedTarget(minecraft, player);
        Started started = new Started(COMBO.start(), attack, speed, attack.lengthTicks(speed), Swings.get(attack.animation()),
                kind != Moveset.Kind.AIR, kind, target, type.impact().reach());
        // Sent before the sprint stops: the server checks a dash attack against the sprint it still sees.
        ClientPlayNetworking.send(new AttackPayload(kind, target == null ? -1 : target.getId(), player.getX(), player.getY(), player.getZ(),
                player.getYRot()));
        attacksStarted++;
        if (started.begin() > now) {
            // Buffered tap: play the animation when the current attack has recovered, not in the middle of it
            // (starting early cut the previous swing short – spamming looked wild).
            pending = started;
        } else {
            pending = null;
            begin(player, started);
        }
        return true;
    }

    /**
     * the choice of the attack: rising in the air → air attack, sprinting for a moment → dash attack,
     * otherwise the next combo attack.
     */
    private static Moveset.Kind kind(LocalPlayer player, Moveset moveset) {
        if (moveset.air().isPresent() && !player.onGround() && !player.isInWater() && !player.isPassenger()
                && !player.getAbilities().flying && player.getDeltaMovement().y > MIN_AIR_ATTACK_Y_VELOCITY) {
            return Moveset.Kind.AIR;
        }
        if (moveset.dash().isPresent() && player.isSprinting() && sprintTicks >= MIN_SPRINT_TICKS_FOR_DASH) {
            return Moveset.Kind.DASH;
        }
        return Moveset.Kind.COMBO;
    }

    /**
     * Whether the weapon swings through the targeted block: it has no collision (grass, flowers, cobwebs, …) and a
     * living entity stands behind it within the weapon's reach – like the reference mod Cut Through. Without an
     * enemy behind it the block is mined as in vanilla (a sword cuts cobwebs, grass breaks; owner decision
     * 2026-12-10).
     */
    static boolean swingsThrough(Minecraft minecraft, LocalPlayer player) {
        if (!(minecraft.hitResult instanceof BlockHitResult block) || minecraft.level == null || player.getMainHandItem().isEmpty()
                || rules == null) {
            return false;
        }
        BlockPos pos = block.getBlockPos();
        if (!minecraft.level.getBlockState(pos).getCollisionShape(minecraft.level, pos).isEmpty()) {
            return false;
        }
        Optional<WeaponType> type = WeaponTypes.of(minecraft.level.registryAccess(), player.getMainHandItem(), rules.weaponTypesByName())
                .map(net.minecraft.core.Holder::value);
        double reach = Math.max(player.entityInteractionRange(), type.map(WeaponType::reach).orElse(0.0F))
                + type.map(t -> (double) t.impact().reach()).orElse(0.0);
        return enemyBehind(player, reach) != null;
    }

    /** The living entity on the view line within {@code reach}, looking through blocks without collision. */
    static net.minecraft.world.entity.LivingEntity enemyBehind(LocalPlayer player, double reach) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult wall = player.level().clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
        }
        net.minecraft.world.phys.EntityHitResult entity = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player, eye, end, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
                candidate -> candidate instanceof net.minecraft.world.entity.LivingEntity living && living.isAlive()
                        && !candidate.isSpectator() && candidate.isPickable(), eye.distanceToSqr(end));
        return entity != null && entity.getEntity() instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }

    /**
     * Whether vanilla's held-down mining must not run: a weapon is held, True Combat attacks and the targeted block
     * is one the weapon swings through.
     */
    /**
     * The mace uses the sword combos (owner decision 2026-12-05), but its vanilla smash attack after a fall stays:
     * falling far enough (vanilla's rule: more than 1.5 blocks, not gliding), the click goes to vanilla.
     */
    private static boolean maceSmash(LocalPlayer player) {
        return player.getMainHandItem().is(net.minecraft.world.item.Items.MACE) && player.fallDistance > 1.5
                && !player.isFallFlying();
    }

    public static boolean blocksMining(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        return rules != null && rules.weaponMovesets() && player != null && minecraft.level != null
                && swingsThrough(minecraft, player)
                && WeaponTypes.of(minecraft.level.registryAccess(), player.getMainHandItem(), rules.weaponTypesByName()).isPresent();
    }

    private static void begin(LocalPlayer player, Started started) {
        GuardClient.lowerForAttack(player);
        current = started;
        currentYaw = player.getYRot();
        currentOrigin = player.position();
        CombatAnimations.play(player, started.attack().animation(), started.attack().fadeTicks(), started.speed(), started.length());
        if (net.mavenmc.combat.TrueCombat.config().firstPersonView() == net.mavenmc.combat.config.CombatConfig.FirstPersonView.VANILLA) {
            // Vanilla first person: at least the vanilla arm swing shows the attack there.
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), false);
        }
        // Attacks stop the sprint at once instead of sliding on; the attack's own motion follows.
        player.setSprinting(false);
        if (started.kind() != Moveset.Kind.AIR) {
            player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
        }
    }

    /** Starts a buffered attack when it is due and moves the player along the attack (end of each client tick). */
    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        sprintTicks = player.isSprinting() ? sprintTicks + 1 : 0;
        long now = minecraft.level.getGameTime();
        if (pending != null && now >= pending.begin()) {
            Started due = pending;
            pending = null;
            begin(player, due);
        }
        if (current != null) {
            if (now >= current.begin() + current.length()) {
                current = null;
            } else {
                rootMotion(player, current, now);
            }
        }
    }

    /**
     * Root motion: the player moves as far as the animation's root moves during the next tick (this moves the
     * entity along the animation instead of drawing the motion into the model). Movement collisions stay vanilla.
     */
    private static void rootMotion(LocalPlayer player, Started started, long now) {
        if (!started.rootMotion() || started.swing().isEmpty() || now < started.begin()) {
            return;
        }
        Swings.Swing swing = started.swing().get();
        float t0 = (now - started.begin()) * started.speed() / 20.0F;
        float t1 = (now + 1 - started.begin()) * started.speed() / 20.0F;
        float scale = traceScale(player, started, swing);
        double[] a = RootTrace.apply(swing.rootAt(t0), scale);
        double[] b = RootTrace.apply(swing.rootAt(t1), scale);
        double[] step = ObbMath.toWorldOffset(b[0] - a[0], 0.0, b[2] - a[2], currentYaw);
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(step[0], motion.y, step[2]);
    }

    /** Root motion scale towards the aimed target: the step stops in reach in front of it (the same on the server). */
    private static float traceScale(LocalPlayer player, Started started, Swings.Swing swing) {
        net.minecraft.world.entity.LivingEntity target = started.target();
        if (target == null || !target.isAlive() || !RootTrace.traces(started.kind())) {
            return 1.0F;
        }
        double[] end = swing.rootAt(swing.length());
        return RootTrace.scale(currentOrigin.x, currentOrigin.z, currentYaw, target.getX(), target.getZ(),
                target.getBbWidth() + player.getBbWidth(), started.reach(), Math.hypot(end[0], end[2]));
    }

    /**
     * The living entity under the crosshair (up to {@link net.mavenmc.combat.attack.AttackServer#MAX_AIM_DISTANCE}
     * blocks, not behind blocks): the attack steps up to it instead of into it.
     */
    private static net.minecraft.world.entity.LivingEntity aimedTarget(Minecraft minecraft, LocalPlayer player) {
        if (minecraft.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                && hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity living && living.isAlive()) {
            return living;
        }
        double range = net.mavenmc.combat.attack.AttackServer.MAX_AIM_DISTANCE;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(range));
        HitResult block = player.level().clip(new net.minecraft.world.level.ClipContext(eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        net.minecraft.world.phys.EntityHitResult entity = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                player, eye, end, player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0),
                candidate -> candidate instanceof net.minecraft.world.entity.LivingEntity living && living.isAlive()
                        && !candidate.isSpectator() && candidate.isPickable(), eye.distanceToSqr(end));
        return entity != null && entity.getEntity() instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
    }

    /** Whether the own attack is running: the walking input is ignored (KeyboardInputMixin). */
    public static boolean isMovementLocked() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level != null && (COMBO.isAttacking(minecraft.level.getGameTime()) || GuardClient.isStunned(minecraft));
    }

    /** Attacks started on this client (client game test). */
    public static int attacksStarted() {
        return attacksStarted;
    }

    /** Index of the last combo attack (client game test). */
    public static int comboIndex() {
        return COMBO.index();
    }

    /** Animation of the attack running or waiting on this client (client game test, bench). */
    public static Identifier currentAnimation() {
        Started shown = pending != null ? pending : current;
        return shown == null ? null : shown.attack().animation();
    }
}
