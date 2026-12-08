package net.mavenmc.healthbar.numbers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class FloatingNumberTest {
    private static final FloatingNumber.Ground AIR = (x, y, z) -> false;

    @Test
    void startsAboveTheHeadJumpsUpAndFallsBack() {
        FloatingNumber n = FloatingNumber.spawn("3", 0xFFFF0000, 0, 2, 0, new double[3], 0, 1, 0.6, new Random(1));
        assertEquals(2.25, n.y, 1e-9);
        double top = n.y;
        boolean rose = false;
        for (int i = 0; i < 8; i++) {
            n.tick(AIR);
            if (n.y > top) {
                rose = true;
            }
        }
        assertTrue(rose, "the number should jump up first");
        while (n.tick(AIR)) {
            // until it disappears
        }
        assertTrue(n.y < 2.25 + 1.5);
        assertEquals(FloatingNumber.LIFETIME + 1, n.age());
    }

    @Test
    void jumpsTowardsTheCameraSide() {
        // Camera looks along +z: the number moves to -z (towards the camera).
        FloatingNumber n = FloatingNumber.spawn("3", 0, 0, 2, 0, new double[3], 0, 1, 0.6, new Random(2));
        n.tick(AIR);
        assertTrue(n.z < 0.0);
    }

    @Test
    void landsOnSolidGround() {
        FloatingNumber n = FloatingNumber.spawn("3", 0, 0, 1, 0, new double[3], 0, 1, 0.6, new Random(3));
        FloatingNumber.Ground floor = (x, y, z) -> y < 1.0;
        for (int i = 0; i < FloatingNumber.LIFETIME; i++) {
            n.tick(floor);
            assertTrue(n.y >= 1.0, "fell through the floor at tick " + i);
        }
        assertFalse(n.tick(floor) && n.tick(floor));
    }
}
