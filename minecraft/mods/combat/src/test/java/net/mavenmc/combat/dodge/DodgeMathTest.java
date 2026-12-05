package net.mavenmc.combat.dodge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DodgeMathTest {
    private static final double EPSILON = 1.0E-6;

    private static void assertDirection(double x, double z, double[] actual) {
        assertEquals(x, actual[0], EPSILON, "x");
        assertEquals(z, actual[1], EPSILON, "z");
    }

    @Test
    void forwardFollowsTheViewDirection() {
        assertDirection(0, 1, DodgeMath.worldDirection(0, 1, 0));      // yaw 0 faces south (+Z)
        assertDirection(-1, 0, DodgeMath.worldDirection(0, 1, 90));    // yaw 90 faces west (-X)
        assertDirection(0, -1, DodgeMath.worldDirection(0, 1, 180));   // north
    }

    @Test
    void sidewaysAndBackwards() {
        assertDirection(1, 0, DodgeMath.worldDirection(1, 0, 0));      // left while facing south = east (+X)
        assertDirection(-1, 0, DodgeMath.worldDirection(-1, 0, 0));    // right = west
        assertDirection(0, -1, DodgeMath.worldDirection(0, -1, 0));    // back
    }

    @Test
    void diagonalsAreNormalised() {
        double[] diagonal = DodgeMath.worldDirection(1, 1, 0);
        assertEquals(1.0, Math.hypot(diagonal[0], diagonal[1]), EPSILON);
        assertDirection(Math.sqrt(0.5), Math.sqrt(0.5), diagonal);
    }

    @Test
    void noInputRollsForward() {
        assertDirection(0, 1, DodgeMath.worldDirection(0, 0, 0));
    }

    @Test
    void startSpeedCoversTheDistance() {
        double speed = DodgeMath.startSpeed(3, 0.6F, false);
        double drag = 0.6F * 0.91;
        assertEquals(3.0, speed / (1 - drag), 1.0E-3);
        assertTrue(DodgeMath.startSpeed(3, 0.98F, false) < speed, "ice: slower start, longer slide");
        assertEquals(3 * 0.5 * 0.2, DodgeMath.startSpeed(3, 0.6F, true), EPSILON);
    }

    @Test
    void acrobatSpeedsUpTheRecharge() {
        assertEquals(80, DodgeMath.rechargeTicks(4, 0));
        assertEquals(73, DodgeMath.rechargeTicks(4, 0.1));   // Acrobat I: 80 / 1.1
        assertEquals(50, DodgeMath.rechargeTicks(4, 0.6));   // Acrobat III on chest and legs: 80 / 1.6
        assertEquals(80, DodgeMath.rechargeTicks(4, -1));    // negative bonus is ignored
        assertEquals(1, DodgeMath.rechargeTicks(0, 0));
    }

    @Test
    void directionsFromClientsAreChecked() {
        assertTrue(DodgeMath.isValidDirection(0, 1));
        assertTrue(DodgeMath.isValidDirection(0.7071F, -0.7071F));
        assertFalse(DodgeMath.isValidDirection(0, 0));
        assertFalse(DodgeMath.isValidDirection(5, 0));
        assertFalse(DodgeMath.isValidDirection(Float.NaN, 1));
        assertFalse(DodgeMath.isValidDirection(Float.POSITIVE_INFINITY, 0));
    }

    @Test
    void rollAnimationTurnsOnceAndTucksInAndOut() {
        assertEquals(0.0F, DodgeMath.rollAngle(0), 1.0E-4);
        assertEquals(180.0F, DodgeMath.rollAngle(0.5F), 1.0E-4);
        assertEquals(360.0F, DodgeMath.rollAngle(1), 1.0E-4);
        assertTrue(DodgeMath.rollAngle(0.1F) < 36.0F, "slow start");
        assertEquals(0.0F, DodgeMath.tuck(0), 1.0E-4);
        assertEquals(1.0F, DodgeMath.tuck(0.5F), 1.0E-4);
        assertEquals(0.0F, DodgeMath.tuck(1), 1.0E-4);
    }
}
