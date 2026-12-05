package net.mavenmc.timber.fell;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Geometry of the falling-tree animation (no Minecraft types, unit-tested). */
public final class FallMath {
    /** Duration of the fall in ticks (1.2 s). */
    public static final int FALL_TICKS = 24;
    /** The transformation is updated every {@code STEP} ticks; the client interpolates in between. */
    public static final int STEP = 2;

    private FallMath() {
    }

    /** Tilt angle in radians after {@code tick} ticks: accelerating like a real fall, 90° at the end. */
    public static float angle(int tick) {
        float t = Math.clamp((float) tick / FALL_TICKS, 0.0F, 1.0F);
        return (float) (Math.PI / 2) * t * t;
    }

    /**
     * Rotation that tips the tree towards the horizontal direction ({@code dx}, {@code dz}): rotating "up" by
     * 90° yields that direction.
     */
    public static Quaternionf rotation(float angle, int dx, int dz) {
        return new Quaternionf().rotateAxis(angle, dz, 0, -dx);
    }

    /** Where the block corner at {@code offset} (relative to the pivot) is after the rotation. */
    public static Vector3f rotated(Quaternionf rotation, Vector3f offset) {
        return rotation.transform(new Vector3f(offset));
    }
}
