package net.mavenmc.combat.attack;

/**
 * Oriented boxes (Epic Fight's OBB colliders): building them from a joint transform and testing them against entity
 * bounding boxes with the separating axis theorem. Pure maths, unit-tested.
 */
public final class ObbMath {
    private ObbMath() {
    }

    /**
     * An oriented box.
     *
     * @param center centre (world)
     * @param axes   three unit axes (world)
     * @param half   half size along each axis
     */
    public record Obb(double[] center, double[][] axes, double[] half) {
    }

    /**
     * Builds the box of a collider on a joint, in the player's frame (x left, y up, z forward).
     *
     * @param joint  rotation (3×3, row-major) followed by the origin, as recorded by {@link Swings}
     * @param size   half size of the box in joint space
     * @param offset centre of the box in joint space
     */
    public static Obb fromJoint(double[] joint, double[] size, double[] offset) {
        double[][] axes = new double[3][3];
        for (int axis = 0; axis < 3; axis++) {
            for (int row = 0; row < 3; row++) {
                axes[axis][row] = joint[row * 3 + axis];
            }
        }
        orthonormalize(axes);
        double[] center = new double[3];
        for (int row = 0; row < 3; row++) {
            center[row] = joint[9 + row] + axes[0][row] * offset[0] + axes[1][row] * offset[1] + axes[2][row] * offset[2];
        }
        return new Obb(center, axes, size.clone());
    }

    /**
     * Moves a box from the player's frame into the world.
     *
     * @param yaw player yaw in degrees (Minecraft: 0 = south, 90 = west)
     */
    public static Obb toWorld(Obb local, double x, double y, double z, float yaw) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        // Player frame: left = (cos, 0, sin), up = (0, 1, 0), forward = (-sin, 0, cos).
        double[] center = local.center();
        double[] world = {x + center[0] * cos - center[2] * sin, y + center[1], z + center[0] * sin + center[2] * cos};
        double[][] axes = new double[3][];
        for (int i = 0; i < 3; i++) {
            double[] a = local.axes()[i];
            axes[i] = new double[]{a[0] * cos - a[2] * sin, a[1], a[0] * sin + a[2] * cos};
        }
        return new Obb(world, axes, local.half());
    }

    /** Converts a point of the player's frame into a world offset (used for root motion). */
    public static double[] toWorldOffset(double left, double up, double forward, float yaw) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        return new double[]{left * cos - forward * sin, up, left * sin + forward * cos};
    }

    /** Whether the box overlaps an axis-aligned box (separating axis test, 15 axes). */
    public static boolean intersects(Obb obb, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        double[] boxCenter = {(minX + maxX) / 2, (minY + maxY) / 2, (minZ + maxZ) / 2};
        double[] boxHalf = {(maxX - minX) / 2, (maxY - minY) / 2, (maxZ - minZ) / 2};
        double[] d = {obb.center()[0] - boxCenter[0], obb.center()[1] - boxCenter[1], obb.center()[2] - boxCenter[2]};
        double[][] world = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        for (double[] axis : world) {
            if (separated(axis, d, obb, boxHalf)) {
                return false;
            }
        }
        for (double[] axis : obb.axes()) {
            if (separated(axis, d, obb, boxHalf)) {
                return false;
            }
        }
        for (double[] a : world) {
            for (double[] b : obb.axes()) {
                double[] cross = {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
                double length = Math.sqrt(dot(cross, cross));
                if (length < 1.0E-9) {
                    continue; // parallel axes: already covered
                }
                cross[0] /= length;
                cross[1] /= length;
                cross[2] /= length;
                if (separated(cross, d, obb, boxHalf)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean separated(double[] axis, double[] d, Obb obb, double[] boxHalf) {
        double obbRadius = 0;
        for (int i = 0; i < 3; i++) {
            obbRadius += obb.half()[i] * Math.abs(dot(obb.axes()[i], axis));
        }
        double boxRadius = boxHalf[0] * Math.abs(axis[0]) + boxHalf[1] * Math.abs(axis[1]) + boxHalf[2] * Math.abs(axis[2]);
        return Math.abs(dot(d, axis)) > obbRadius + boxRadius;
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    /** Gram-Schmidt: interpolated rotations are slightly skewed. */
    private static void orthonormalize(double[][] axes) {
        normalize(axes[0]);
        double p = dot(axes[1], axes[0]);
        for (int i = 0; i < 3; i++) {
            axes[1][i] -= axes[0][i] * p;
        }
        normalize(axes[1]);
        double[] a = axes[0];
        double[] b = axes[1];
        double[] c = {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
        // Keep the handedness of the recorded third axis.
        if (dot(c, axes[2]) < 0) {
            c[0] = -c[0];
            c[1] = -c[1];
            c[2] = -c[2];
        }
        axes[2] = c;
    }

    private static void normalize(double[] v) {
        double length = Math.sqrt(dot(v, v));
        if (length > 1.0E-9) {
            v[0] /= length;
            v[1] /= length;
            v[2] /= length;
        }
    }
}
