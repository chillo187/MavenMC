package net.mavenmc.perspective.view;

/** Angles and input directions (Minecraft convention: yaw 0 = +z, yaw 90 = -x, pitch positive = down). */
public final class AimMath {
    private AimMath() {
    }

    /** Angle in the range -180 (inclusive) to 180. */
    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        }
        if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }

    public static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float pitchTo(double dx, double dy, double dz) {
        return (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    /** {@code from} moved by {@code amount} (0–1) of the shortest way towards {@code to}; keeps full turns. */
    public static float approach(float from, float to, float amount) {
        return from + wrapDegrees(to - from) * amount;
    }

    /** Share of the remaining way covered in {@code seconds}, independent of the frame rate. */
    public static float ease(double seconds, double speed) {
        return (float) (1.0 - Math.exp(-Math.max(0.0, seconds) * speed));
    }

    /**
     * Walking input (x = left, y = forward) relative to the camera, expressed relative to the player.
     *
     * @param delta camera yaw minus player yaw
     */
    public static float[] rotateInput(float left, float forward, float delta) {
        double radians = Math.toRadians(delta);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new float[] {(float) (left * cos - forward * sin), (float) (forward * cos + left * sin)};
    }

    /** Yaw of the walking direction for input (x = left, y = forward) relative to the camera. */
    public static float walkingYaw(float left, float forward, float cameraYaw) {
        return cameraYaw + (float) Math.toDegrees(Math.atan2(-left, forward));
    }

    /**
     * Opacity (0–1) of the own character.
     *
     * @param distance  from the camera to the character
     * @param fadeStart distance at which it begins to fade; from a third of it on it has {@code minimum}
     */
    public static float characterAlpha(double distance, double fadeStart, float minimum) {
        double end = fadeStart / 3.0;
        double share = Math.clamp((distance - end) / (fadeStart - end), 0.0, 1.0);
        return (float) (minimum + (1.0 - minimum) * share);
    }

    /** Opacity (0–255) of the view name: full, then a fade at the end, 0 when its time is over. */
    public static int nameAlpha(double age, double duration, double fade) {
        if (age < 0.0 || age >= duration) {
            return 0;
        }
        double left = duration - age;
        return left >= fade ? 255 : (int) (255.0 * left / fade);
    }
}
