package net.mavenmc.perspective.view;

/**
 * Flight attitude with three free axes: where the character looks ({@code f}) and where his back points ({@code u}).
 * Unlike yaw and pitch it has no limit at straight up or down, so loopings are possible. Positive angles: roll to the
 * right, pitch down, yaw to the right (like mouse movement).
 */
public final class Orientation {
    /** Below this horizontal length of the look direction its yaw is not defined. */
    private static final double MIN_HORIZONTAL = 1.0e-4;

    private double fx;
    private double fy;
    private double fz;
    private double ux;
    private double uy;
    private double uz;
    /** Last defined yaw, continuous over full turns. */
    private float yaw;

    public Orientation(float yaw, float pitch, float roll) {
        set(yaw, pitch, roll);
    }

    public void set(float newYaw, float newPitch, float newRoll) {
        yaw = newYaw;
        double y = Math.toRadians(newYaw);
        double p = Math.toRadians(newPitch);
        fx = -Math.sin(y) * Math.cos(p);
        fy = -Math.sin(p);
        fz = Math.cos(y) * Math.cos(p);
        double[] up = levelUp(newYaw, newPitch);
        ux = up[0];
        uy = up[1];
        uz = up[2];
        roll(newRoll);
    }

    /** The back direction without roll. */
    private static double[] levelUp(float yaw, float pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new double[] {-Math.sin(y) * Math.sin(p), Math.cos(p), Math.cos(y) * Math.sin(p)};
    }

    public void roll(double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double rx = fy * uz - fz * uy;
        double ry = fz * ux - fx * uz;
        double rz = fx * uy - fy * ux;
        ux = ux * cos + rx * sin;
        uy = uy * cos + ry * sin;
        uz = uz * cos + rz * sin;
        clean();
    }

    public void pitch(double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double ox = fx;
        double oy = fy;
        double oz = fz;
        fx = ox * cos - ux * sin;
        fy = oy * cos - uy * sin;
        fz = oz * cos - uz * sin;
        ux = ux * cos + ox * sin;
        uy = uy * cos + oy * sin;
        uz = uz * cos + oz * sin;
        clean();
    }

    /** Turns around the character's own back axis. */
    public void yaw(double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double rx = fy * uz - fz * uy;
        double ry = fz * ux - fx * uz;
        double rz = fx * uy - fy * ux;
        fx = fx * cos + rx * sin;
        fy = fy * cos + ry * sin;
        fz = fz * cos + rz * sin;
        clean();
    }

    /** Turns around the vertical axis of the world (curves while banking). */
    public void turn(double degrees) {
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double x = fx;
        fx = x * cos - fz * sin;
        fz = fz * cos + x * sin;
        x = ux;
        ux = x * cos - uz * sin;
        uz = uz * cos + x * sin;
        clean();
    }

    /** Removes rounding errors (both directions length 1 and at a right angle) and follows the yaw. */
    private void clean() {
        double length = Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= length;
        fy /= length;
        fz /= length;
        double along = ux * fx + uy * fy + uz * fz;
        ux -= along * fx;
        uy -= along * fy;
        uz -= along * fz;
        length = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= length;
        uy /= length;
        uz /= length;
        if (Math.hypot(fx, fz) > MIN_HORIZONTAL) {
            yaw += AimMath.wrapDegrees(AimMath.yawTo(fx, fz) - yaw);
        }
    }

    public float yaw() {
        return yaw;
    }

    /** -90 (up) to 90 (down). */
    public float pitch() {
        return AimMath.pitchTo(fx, fy, fz);
    }

    /** Tilt against the horizon, -180 to 180. */
    public float roll() {
        double[] up = levelUp(yaw, pitch());
        double y = Math.toRadians(yaw);
        double right = -Math.cos(y) * ux - Math.sin(y) * uz;
        return (float) Math.toDegrees(Math.atan2(right, ux * up[0] + uy * up[1] + uz * up[2]));
    }
}
