package net.mavenmc.combat.dodge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DodgeChargesTest {
    @Test
    void usedChargeComesBackAfterTheRechargeTime() {
        DodgeCharges charges = new DodgeCharges(1);
        assertTrue(charges.tryUse(100));
        assertFalse(charges.tryUse(200), "no charge left");
        for (int tick = 1; tick < 80; tick++) {
            assertFalse(charges.tick(1, 80), "tick " + tick);
        }
        assertTrue(charges.tick(1, 80));
        assertEquals(1, charges.charges());
        assertEquals(0, charges.progress());
        assertTrue(charges.tryUse(300));
    }

    @Test
    void chargesRefillOneAfterAnother() {
        DodgeCharges charges = new DodgeCharges(3);
        assertTrue(charges.tryUse(0));
        assertTrue(charges.tryUse(DodgeMath.MIN_TICKS_BETWEEN_ROLLS));
        assertEquals(1, charges.charges());
        for (int tick = 0; tick < 10; tick++) {
            charges.tick(3, 10);
        }
        assertEquals(2, charges.charges());
        for (int tick = 0; tick < 10; tick++) {
            charges.tick(3, 10);
        }
        assertEquals(3, charges.charges());
        assertFalse(charges.tick(3, 10), "full: nothing changes");
    }

    @Test
    void rollsNeedAShortGapEvenWithCharges() {
        DodgeCharges charges = new DodgeCharges(2);
        assertTrue(charges.tryUse(50));
        assertFalse(charges.tryUse(50 + DodgeMath.MIN_TICKS_BETWEEN_ROLLS - 1));
        assertTrue(charges.tryUse(50 + DodgeMath.MIN_TICKS_BETWEEN_ROLLS));
    }

    @Test
    void fewerMaxChargesClampTheState() {
        DodgeCharges charges = new DodgeCharges(3);
        assertTrue(charges.tick(1, 80));
        assertEquals(1, charges.charges());
    }
}
