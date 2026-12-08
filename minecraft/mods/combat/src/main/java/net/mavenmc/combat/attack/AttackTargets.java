package net.mavenmc.combat.attack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.mavenmc.combat.weapon.AttackPhase;
import net.mavenmc.combat.weapon.Collider;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds the targets of an attack on the server (hit boxes along the swing, line of sight, allies). */
public final class AttackTargets {
    /** Search radius around the player: the longest collider (greatsword) reaches about 3.5 blocks. */
    private static final double SEARCH = 5.0;
    /** From this distance between expected and real position on, the blade is checked at both. */
    private static final double ACTUAL_POSITION_GAP = 0.25;

    private AttackTargets() {
    }

    /**
     * Targets the swing touches between two animation times (the collider is swept from the previous to
     * the current pose with several boxes, more for faster swings). Nearest first.
     *
     * @param origin  where the attacker's feet are at an animation time (the attack moves the player)
     * @param exclude targets already hit in this phase
     */
    public static List<LivingEntity> sweep(ServerPlayer player, java.util.function.Function<Float, Vec3> origin, Swings.Swing swing, AttackPhase phase, Collider collider,
                                           float from, float to, float playSpeed, Set<LivingEntity> exclude) {
        int samples = Math.max(Math.round(collider.count() * playSpeed), collider.count());
        double[] size = {collider.size().x, collider.size().y, collider.size().z};
        double[] center = {collider.center().x, collider.center().y, collider.center().z};
        List<ObbMath.Obb> boxes = new ArrayList<>();
        float yaw = player.getYRot();
        Vec3 actual = player.position();
        for (int i = 0; i < samples; i++) {
            float t = samples == 1 ? to : from + (to - from) * i / (samples - 1);
            for (AttackPhase.Joint joint : phase.joints()) {
                double[] transform = swing.jointAt(joint, t);
                if (transform != null) {
                    Vec3 position = origin.apply(t);
                    boxes.add(ObbMath.toWorld(ObbMath.fromJoint(transform, size, center), position.x, position.y, position.z, yaw));
                    // The expected position (animation) can lead the real one when the attack's step was stopped, e.g.
                    // by the target itself: the blade is then also checked where the player really stands, so close
                    // targets are not swept over.
                    if (position.distanceToSqr(actual) > ACTUAL_POSITION_GAP * ACTUAL_POSITION_GAP) {
                        boxes.add(ObbMath.toWorld(ObbMath.fromJoint(transform, size, center), actual.x, actual.y, actual.z, yaw));
                    }
                }
            }
        }
        List<LivingEntity> found = new ArrayList<>();
        AABB search = player.getBoundingBox().move(origin.apply(to).subtract(player.position())).inflate(SEARCH)
                .minmax(player.getBoundingBox().inflate(SEARCH));
        for (Entity entity : player.level().getEntities(player, search, AttackTargets::attackable)) {
            if (!(entity instanceof LivingEntity target) || exclude.contains(target)) {
                continue;
            }
            AABB box = target.getBoundingBox();
            for (ObbMath.Obb obb : boxes) {
                if (ObbMath.intersects(obb, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)) {
                    if (valid(player, target)) {
                        found.add(target);
                    }
                    break;
                }
            }
        }
        found.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        return found;
    }

    /** Fallback for animations without swing data: everything inside a cone in front of the player. */
    public static List<LivingEntity> cone(ServerPlayer player, float reach, WeaponAttack attack, Set<LivingEntity> exclude) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        AABB search = player.getBoundingBox().inflate(reach + 1.0);
        List<LivingEntity> found = new ArrayList<>();
        for (Entity entity : player.level().getEntities(player, search, AttackTargets::attackable)) {
            if (!(entity instanceof LivingEntity target) || exclude.contains(target) || !valid(player, target)) {
                continue;
            }
            AABB box = target.getBoundingBox();
            Vec3 closest = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY),
                    Math.clamp(eye.z, box.minZ, box.maxZ));
            if (eye.distanceTo(closest) > reach) {
                continue;
            }
            Vec3 direction = box.getCenter().subtract(eye);
            if (HitMath.inArea(attack.shape(), attack.angle(), look.x, look.y, look.z, direction.x, direction.y, direction.z)) {
                found.add(target);
            }
        }
        found.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        return found;
    }

    private static boolean valid(ServerPlayer player, LivingEntity target) {
        return !player.isAlliedTo(target) && !player.isPassengerOfSameVehicle(target) && player.hasLineOfSight(target);
    }

    private static boolean attackable(Entity entity) {
        return entity.isAlive() && entity.isAttackable() && !entity.isSpectator();
    }
}
