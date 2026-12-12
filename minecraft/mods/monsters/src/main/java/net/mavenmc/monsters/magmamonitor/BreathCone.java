package net.mavenmc.monsters.magmamonitor;

/** Geometry of the fire breath: is a point inside the cone in front of the mouth? Pure math (unit tested). */
public final class BreathCone {
    private BreathCone() {
    }

    /**
     * @param origin    mouth position (x, y, z)
     * @param direction breath direction, normalised (x, y, z)
     * @param point     point to test (x, y, z)
     * @param range     length of the cone in blocks
     * @param cosHalfAngle cosine of the half opening angle
     */
    public static boolean contains(double[] origin, double[] direction, double[] point, double range,
            double cosHalfAngle) {
        double dx = point[0] - origin[0];
        double dy = point[1] - origin[1];
        double dz = point[2] - origin[2];
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance > range) {
            return false;
        }
        if (distance < 1.0E-6) {
            return true;
        }
        double along = (dx * direction[0] + dy * direction[1] + dz * direction[2]) / distance;
        return along >= cosHalfAngle;
    }
}
