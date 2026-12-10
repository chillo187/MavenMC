package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HealthTextTest {
    @Test
    void valueDropsTrailingZero() {
        assertEquals("14 / 20", HealthText.format(14.0F, 20.0F, HealthText.Mode.VALUE));
        assertEquals("2.5 / 20", HealthText.format(2.5F, 20.0F, HealthText.Mode.VALUE));
        assertEquals("0.1 / 20", HealthText.format(0.01F, 20.0F, HealthText.Mode.VALUE));
    }

    @Test
    void percentNeverShowsZeroOrFullWhileHurt() {
        assertEquals("70%", HealthText.format(14.0F, 20.0F, HealthText.Mode.PERCENT));
        assertEquals("40x", HealthText.format(40.0F, 40.0F, HealthText.Mode.COUNT));
        assertEquals("4.5", HealthText.damage(4.5F, true));
        assertEquals("5", HealthText.damage(4.5F, false));
        assertEquals("4", HealthText.damage(4.05F, false));
        assertEquals("1", HealthText.damage(0.3F, false));
        assertTrue(HealthText.allowed(HealthText.Mode.COUNT, BarType.TYPE_9));
        assertFalse(HealthText.allowed(HealthText.Mode.COUNT, BarType.TYPE_1));
        assertEquals(1, HealthText.percent(0.01F, 100.0F));
        assertEquals(99, HealthText.percent(199.9F, 200.0F));
        assertEquals(100, HealthText.percent(20.0F, 20.0F));
        assertEquals("", HealthText.format(5.0F, 20.0F, HealthText.Mode.NONE));
    }
}
