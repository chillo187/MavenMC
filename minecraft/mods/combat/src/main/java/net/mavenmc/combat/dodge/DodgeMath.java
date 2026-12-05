package net.mavenmc.combat.dodge;

/** Pure maths of the dodge roll (no Minecraft state), unit-tested. */
public final class DodgeMath {
    /** Minimum time between two rolls in ticks, even with several charges (one roll takes about this long). */
    public static final int MIN_TICKS_BETWEEN_ROLLS = 10;
    /** Length of the roll animation in ticks (one somersault). */
    public static final int ANIMATION_TICKS = 10;
    /** Horizontal drag of a player standing in water (vanilla fluid movement). */
    private static final double WATER_DRAG = 0.8;
    /** Vanilla multiplies the block friction with this factor for walking entities. */
    private static final double GROUND_DRAG_FACTOR = 0.91;

    private DodgeMath() {
    }

    /**
     * Direction of the roll in the world as a unit vector {@code {x, z}}.
     *
     * @param strafe  sideways input, positive = left (vanilla {@code ClientInput.getMoveVector().x})
     * @param forward forward input, positive = forward (vanilla {@code getMoveVector().y})
     * @param yRot    the player's yaw in degrees (0 = facing +Z / south)
     * @return the movement direction; without movement input the view direction
     */
    public static double[] worldDirection(float strafe, float forward, float yRot) {
        double s = strafe;
        double f = forward;
        double length = Math.sqrt(s * s + f * f);
        if (length < 1.0E-3) {
            s = 0;
            f = 1;
            length = 1;
        }
        s /= length;
        f /= length;
        double radians = Math.toRadians(yRot);
        double sin = Math.sin(radians);
        double cos = Math.cos(radians);
        // Same rotation as vanilla Entity.getInputVector.
        return new double[]{s * cos - f * sin, f * cos + s * sin};
    }

    /**
     * Start speed (blocks per tick) so the player glides {@code distance} blocks before friction stops them:
     * each tick the speed is multiplied by the drag, so the distance is {@code speed / (1 - drag)}.
     *
     * @param distance      wanted distance in blocks
     * @param blockFriction friction of the block below (vanilla: 0.6 for most blocks, 0.98 for ice)
     * @param inWater       the player stands in water (feet): half the distance with water drag
     */
    public static double startSpeed(double distance, float blockFriction, boolean inWater) {
        if (inWater) {
            return distance * 0.5 * (1 - WATER_DRAG);
        }
        double drag = Math.clamp(blockFriction * GROUND_DRAG_FACTOR, 0.0, 0.99);
        return distance * (1 - drag);
    }

    /**
     * Ticks until one used roll is available again.
     *
     * @param cooldownSeconds base cooldown from the config
     * @param speedBonus      extra recharge speed as a fraction (Acrobat: 0.1 per level, chest and legs add up)
     */
    public static int rechargeTicks(int cooldownSeconds, double speedBonus) {
        double speed = 1.0 + Math.max(0.0, speedBonus);
        return Math.max(1, (int) Math.round(cooldownSeconds * 20 / speed));
    }

    /**
     * Rotation of the body during the roll in degrees: one full turn, slow at start and end (smoothstep).
     *
     * @param progress 0 at the start of the roll, 1 at the end
     */
    public static float rollAngle(float progress) {
        float p = Math.clamp(progress, 0.0F, 1.0F);
        return 360.0F * p * p * (3.0F - 2.0F * p);
    }

    /** How far arms and legs are tucked in (0 = normal pose, 1 = fully tucked): in and out once during the roll. */
    public static float tuck(float progress) {
        float p = Math.clamp(progress, 0.0F, 1.0F);
        return (float) Math.sin(Math.PI * p);
    }

    /** Checks a direction received from a client: finite and roughly of length 1. */
    public static boolean isValidDirection(float x, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(z)) {
            return false;
        }
        double lengthSquared = (double) x * x + (double) z * z;
        return lengthSquared > 0.81 && lengthSquared < 1.21;
    }
}
