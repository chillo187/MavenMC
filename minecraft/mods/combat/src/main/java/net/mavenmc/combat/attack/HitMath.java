package net.mavenmc.combat.attack;

import net.mavenmc.combat.weapon.HitShape;

/** Pure maths of the attack hit area (unit-tested). Phase C2 replaces the cone test with swept boxes. */
public final class HitMath {
    private HitMath() {
    }

    /**
     * Whether a target direction lies inside the hit area.
     *
     * @param lookX    attacker's view direction (unit vector)
     * @param toX      direction from the attacker's eyes to the target (any length, not zero)
     * @param angle    half opening angle in degrees
     */
    public static boolean inArea(HitShape shape, float angle, double lookX, double lookY, double lookZ,
                                 double toX, double toY, double toZ) {
        double length = Math.sqrt(toX * toX + toY * toY + toZ * toZ);
        if (length < 1.0E-6) {
            return true;
        }
        double x = toX / length;
        double y = toY / length;
        double z = toZ / length;
        // Horizontal and vertical angle between the view and the target direction.
        double horizontal = Math.abs(angleBetween(lookX, lookZ, x, z));
        double vertical = Math.abs(Math.toDegrees(Math.asin(Math.clamp(y, -1, 1)) - Math.asin(Math.clamp(lookY, -1, 1))));
        return switch (shape) {
            case HORIZONTAL -> horizontal <= angle && vertical <= 45;
            case VERTICAL -> horizontal <= 25 && vertical <= angle;
            case THRUST -> Math.toDegrees(Math.acos(Math.clamp(lookX * x + lookY * y + lookZ * z, -1, 1))) <= angle;
        };
    }

    /** Signed angle in degrees between two horizontal directions. */
    static double angleBetween(double ax, double az, double bx, double bz) {
        if ((ax == 0 && az == 0) || (bx == 0 && bz == 0)) {
            return 0;
        }
        return Math.toDegrees(Math.atan2(ax * bz - az * bx, ax * bx + az * bz));
    }

    /** Attack length in ticks from the weapon's vanilla cooldown and the attack's duration factor. */
    public static int durationTicks(float cooldownTicks, float duration) {
        return Math.max(2, Math.round(cooldownTicks * duration));
    }

    /** Tick of the hit inside an attack of the given length. */
    public static int hitTick(int durationTicks, float hitAt) {
        return Math.clamp(Math.round(durationTicks * hitAt), 1, durationTicks);
    }
}
