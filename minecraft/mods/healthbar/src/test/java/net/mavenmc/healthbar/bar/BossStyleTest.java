package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossStyleTest {
    @Test
    void stepsFollowTheOriginals() {
        assertEquals(19, BossStyle.VANILLA.step(false, false));
        assertEquals(19, BossStyle.BAREBONES.step(false, false));
        // EEEAB: setIncrement(35 + 2).
        assertEquals(37, BossStyle.IMMORTAL.step(false, false));
        assertEquals(43, BossStyle.NAMELESS_GUARDIAN.step(true, false));
    }

    @Test
    void vanillaSocketMovesNameAndText() {
        assertEquals(-9, BossStyle.VANILLA.nameY(false));
        assertEquals(-16, BossStyle.VANILLA.nameY(true));
        assertEquals(11, BossStyle.VANILLA.textY(true));
        assertTrue(BossStyle.VANILLA.step(false, true) > 19);
        // Own frames have the socket built in.
        assertEquals(BossStyle.ROYAL.nameY(false), BossStyle.ROYAL.nameY(true));
    }

    @Test
    void eeeabFramesTakeNoHead() {
        assertFalse(BossStyle.IMMORTAL.takesHead());
        assertFalse(BossStyle.NAMELESS_GUARDIAN.takesHead());
        assertTrue(BossStyle.ARCANE.takesHead());
    }

    @Test
    void nextWrapsAround() {
        assertEquals(BossStyle.ARCANE, BossStyle.VANILLA.next(-1));
        assertEquals(BossStyle.BAREBONES, BossStyle.VANILLA.next(1));
    }

    @Test
    void autoColourKeepsTheVanillaColour() {
        // Vanilla order: pink, blue, red, green, yellow, purple, white.
        assertEquals(BossColor.PURPLE, BossColor.AUTO.resolve(5));
        assertEquals(BossColor.PINK, BossColor.AUTO.resolve(0));
        assertEquals(BossColor.RED, BossColor.RED.resolve(5));
        assertEquals(5, BossColor.PURPLE.vanillaIndex());
    }
}
