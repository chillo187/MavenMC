package net.mavenmc.combat.dodge;

/** Pure maths of the dodge roll (no Minecraft state), unit-tested. */
public final class DodgeMath {
    /** Minimum time between two rolls in ticks, even with several charges (one roll takes about this long). */
    /** A new roll only when the previous one has finished (owner decision 2026-12-07; stops roll chaining). */
    public static final int MIN_TICKS_BETWEEN_ROLLS = 13;
    /** The server accepts a roll this much earlier (client and server ticks are not exactly in step). */
    public static final int SERVER_ROLL_TOLERANCE = 2;
    /** Length of the roll animation in ticks (one somersault). */
    public static final int ANIMATION_TICKS = 13; // roll: 0.63 s (owner decision 2026-12-05)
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

    /** Yaw in degrees (Minecraft: 0 = south, 90 = west) of a world direction. */
    public static float yawOf(float x, float z) {
        return (float) Math.toDegrees(Math.atan2(-x, z));
    }

    /**
     * the roll: a roll that goes back (more than 100° away from where the player looks, back-diagonals
     * included) is a backward roll, everything else a forward roll.
     */
    public static boolean rollsBackward(float x, float z, float playerYaw) {
        return Math.abs(wrapDegrees(yawOf(x, z) - playerYaw)) > 100.0F;
    }

    /** Where the body faces during the roll (the model turns): the roll direction, backwards for a back roll. */
    public static float rollBodyYaw(float x, float z, float playerYaw) {
        float yaw = yawOf(x, z);
        return wrapDegrees(rollsBackward(x, z, playerYaw) ? yaw + 180.0F : yaw);
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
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
