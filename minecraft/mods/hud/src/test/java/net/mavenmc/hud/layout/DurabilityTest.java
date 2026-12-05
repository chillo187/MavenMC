package net.mavenmc.hud.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.mavenmc.hud.config.HudConfig.DurabilityStyle;
import org.junit.jupiter.api.Test;

class DurabilityTest {
    @Test
    void textsForEveryStyle() {
        assertEquals("75%", Durability.text(DurabilityStyle.PERCENT, 100, 400));
        assertEquals("300", Durability.text(DurabilityStyle.VALUE, 100, 400));
        assertEquals("", Durability.text(DurabilityStyle.BAR, 100, 400));
        assertEquals("0%", Durability.text(DurabilityStyle.PERCENT, 500, 400));
        assertEquals("100%", Durability.text(DurabilityStyle.PERCENT, 0, 0));
    }

    @Test
    void percentRoundsDownSoAlmostBrokenNeverShowsOneHundred() {
        assertEquals(99, Durability.percent(1, 1561));
        assertEquals(0, Durability.percent(1560, 1561));
    }

    @Test
    void warningBelowThreshold() {
        assertTrue(Durability.isLow(370, 400, 10));
        assertFalse(Durability.isLow(360, 400, 10));
        assertFalse(Durability.isLow(399, 400, 0), "0 switches the warning off");
        assertFalse(Durability.isLow(5, 0, 10), "items without durability never warn");
    }

    @Test
    void colourGoesFromGreenOverYellowToRed() {
        assertEquals(0xFF00FF40, Durability.color(0, 100));
        assertEquals(0xFFFFFF40, Durability.color(50, 100));
        assertEquals(0xFFFF0040, Durability.color(100, 100));
    }
}
