package net.mavenmc.combat.attack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mavenmc.combat.weapon.WeaponAttack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds the targets of an attack on the server (reach, hit area, line of sight, allies). */
public final class AttackTargets {
    private AttackTargets() {
    }

    public static List<LivingEntity> find(ServerPlayer player, float reach, WeaponAttack attack) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        AABB search = player.getBoundingBox().inflate(reach + 1.0);
        List<LivingEntity> found = new ArrayList<>();
        for (Entity entity : player.level().getEntities(player, search, AttackTargets::attackable)) {
            if (!(entity instanceof LivingEntity target) || player.isAlliedTo(target) || player.isPassengerOfSameVehicle(target)) {
                continue;
            }
            AABB box = target.getBoundingBox();
            Vec3 closest = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY),
                    Math.clamp(eye.z, box.minZ, box.maxZ));
            if (eye.distanceTo(closest) > reach) {
                continue;
            }
            Vec3 to = box.getCenter().subtract(eye);
            if (!HitMath.inArea(attack.shape(), attack.angle(), look.x, look.y, look.z, to.x, to.y, to.z)) {
                continue;
            }
            if (!player.hasLineOfSight(target)) {
                continue;
            }
            found.add(target);
        }
        found.sort(Comparator.comparingDouble(target -> target.distanceToSqr(player)));
        return found.size() > attack.maxTargets() ? found.subList(0, attack.maxTargets()) : found;
    }

    private static boolean attackable(Entity entity) {
        return entity.isAlive() && entity.isAttackable() && !entity.isSpectator();
    }
}
