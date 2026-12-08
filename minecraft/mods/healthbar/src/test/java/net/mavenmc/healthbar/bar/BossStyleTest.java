package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BossStyleTest {
    @Test
    void stepsFollowTheOriginals() {
        assertEquals(19, BossStyle.VANILLA.step(false, false));
        assertEquals(19, BossStyle.BAREBONES.step(false, true));
        // EEEAB: setIncrement(35 + 2).
        assertEquals(37, BossStyle.IMMORTAL.step(false, false));
        assertEquals(43, BossStyle.NAMELESS_GUARDIAN.step(true, false));
    }

    @Test
    void textMovesBelowTheHead() {
        assertEquals(7, BossStyle.VANILLA.textY(false));
        assertEquals(8, BossStyle.VANILLA.textY(true));
        assertEquals(22, BossStyle.VANILLA.step(true, true));
    }

    @Test
    void nextWrapsAround() {
        assertEquals(BossStyle.NAMELESS_GUARDIAN, BossStyle.VANILLA.next(-1));
        assertEquals(BossStyle.BAREBONES, BossStyle.VANILLA.next(1));
    }
}
