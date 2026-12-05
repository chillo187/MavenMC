package net.mavenmc.combat.attack;

import net.mavenmc.combat.weapon.HitShape;

/** Pure maths of the attack hit area (unit-tested). The cone is the fallback for animations without swing data; normally {@link ObbMath} decides. */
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
}
