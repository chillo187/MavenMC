package net.mavenmc.timber.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.mavenmc.timber.fell.FallMath;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class FallMathTest {
    @Test
    void angleStartsAtZeroAndEndsFlat() {
        assertEquals(0.0F, FallMath.angle(0), 1e-6);
        assertEquals((float) Math.PI / 2, FallMath.angle(FallMath.FALL_TICKS), 1e-6);
        assertEquals((float) Math.PI / 2, FallMath.angle(FallMath.FALL_TICKS + 10), 1e-6);
    }

    @Test
    void treeTipsTowardsTheFallDirection() {
        Vector3f top = new Vector3f(0, 5, 0);
        Vector3f east = FallMath.rotated(FallMath.rotation((float) Math.PI / 2, 1, 0), top);
        Vector3f north = FallMath.rotated(FallMath.rotation((float) Math.PI / 2, 0, -1), top);

        assertEquals(5, east.x(), 1e-4);
        assertEquals(0, east.y(), 1e-4);
        assertEquals(-5, north.z(), 1e-4);
        assertEquals(0, north.y(), 1e-4);
    }
}
