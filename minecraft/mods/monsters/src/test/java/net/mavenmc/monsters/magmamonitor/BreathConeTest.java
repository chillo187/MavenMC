package net.mavenmc.monsters.magmamonitor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BreathConeTest {
    private static final double[] MOUTH = {0, 0, 0};
    private static final double[] SOUTH = {0, 0, 1};
    private static final double COS_30 = Math.cos(Math.toRadians(30));

    @Test
    void pointStraightAheadWithinRangeIsHit() {
        assertTrue(BreathCone.contains(MOUTH, SOUTH, new double[] {0, 0, 3}, 5, COS_30));
        assertTrue(BreathCone.contains(MOUTH, SOUTH, new double[] {0, 0, 5}, 5, COS_30));
    }

    @Test
    void pointBehindOrBeyondRangeIsNotHit() {
        assertFalse(BreathCone.contains(MOUTH, SOUTH, new double[] {0, 0, -2}, 5, COS_30));
        assertFalse(BreathCone.contains(MOUTH, SOUTH, new double[] {0, 0, 5.1}, 5, COS_30));
    }

    @Test
    void coneOpensThirtyDegreesToEachSide() {
        // 25 degrees off-axis is inside, 35 degrees is outside.
        double in = Math.toRadians(25);
        double out = Math.toRadians(35);
        assertTrue(BreathCone.contains(MOUTH, SOUTH, new double[] {3 * Math.sin(in), 0, 3 * Math.cos(in)}, 5, COS_30));
        assertFalse(BreathCone.contains(MOUTH, SOUTH, new double[] {3 * Math.sin(out), 0, 3 * Math.cos(out)}, 5, COS_30));
    }

    @Test
    void pointAtTheMouthIsHit() {
        assertTrue(BreathCone.contains(MOUTH, SOUTH, new double[] {0, 0, 0}, 5, COS_30));
    }
}
