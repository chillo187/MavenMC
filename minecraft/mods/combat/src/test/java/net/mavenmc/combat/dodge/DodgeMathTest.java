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
    void rollStyleFollowsEpicFight() {
        // Player looks south (yaw 0). South = (0, 1), north = (0, -1), east = (1, 0) is on the player's left.
        assertEquals(0.0F, DodgeMath.yawOf(0, 1), 1.0E-4);
        assertFalse(DodgeMath.rollsBackward(0, 1, 0), "forward");
        assertFalse(DodgeMath.rollsBackward(1, 0, 0), "sideways rolls forward, turned");
        assertEquals(-90.0F, DodgeMath.rollBodyYaw(1, 0, 0), 1.0E-3);
        assertTrue(DodgeMath.rollsBackward(0, -1, 0), "back");
        assertEquals(0.0F, DodgeMath.rollBodyYaw(0, -1, 0), 1.0E-3);
        float d = (float) Math.sqrt(0.5);
        assertTrue(DodgeMath.rollsBackward(d, -d, 0), "back-diagonal rolls backward");
        assertEquals(45.0F, DodgeMath.rollBodyYaw(d, -d, 0), 1.0E-3);
    }
}
